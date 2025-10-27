package controller.SMTP_POP3_Client;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.net.ssl.SSLSocketFactory;

import org.apache.commons.codec.net.QuotedPrintableCodec;

import model.MailMessage;

public class GmailPOP3Client {

	private static GmailPOP3Client instance;
	private Socket socket;
	private BufferedReader in;
	private PrintWriter out;
	private final String pop3Host = "pop.gmail.com";
	private final int pop3Port = 995;

	public GmailPOP3Client() {
		try {
			socket = SSLSocketFactory.getDefault().createSocket(pop3Host, pop3Port);
			in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
			out = new PrintWriter(socket.getOutputStream(), true);

			System.out.println(in.readLine()); // 220 ready to test
		} catch (UnknownHostException e) {
			e.printStackTrace();
		} catch (IOException e) {
			e.printStackTrace();
		}
	}

	// singleton
	public static GmailPOP3Client getInstance() {
		if (instance == null) {
			instance = new GmailPOP3Client();
		}
		return instance;
	}

	private void send(String command) {
		out.println(command);
		out.flush();
	}

	public boolean authenticate(String username, String appPassword) throws IOException {
		send("USER " + username);
		if (!read().startsWith("+OK"))
			return false;

		send("PASS " + appPassword);
		return read().startsWith("+OK");
	}

	public List<MailMessage> listEmails(List<MailMessage> existingMails) throws IOException {
		Map<Integer, String> uidMap = new LinkedHashMap<>(); // giữ đúng thứ tự
		List<MailMessage> newMails = new ArrayList<>();

		// ( UID and index)
		send("UIDL");
		List<String> uidlLines = new ArrayList<>();
		String line;

		while ((line = in.readLine()) != null && !line.equals(".")) {
			uidlLines.add(line.trim());
		}

		Collections.reverse(uidlLines);

		int count = 0;
		int limit = 10; // max email load

		for (String uidLine : uidlLines) {
			System.out.println("UIDL -> " + uidLine);
			String[] parts = uidLine.split(" ");
			if (parts.length >= 2) {
				try {
					int index = Integer.parseInt(parts[0]);
					String uid = parts[1];
					uidMap.put(index, uid);

					count++;
					if (limit > 0 && count >= limit)
						break;
				} catch (NumberFormatException e) {
					System.err.println("⚠️ Không thể phân tích index: " + parts[0]);
				}
			}
		}

		for (Map.Entry<Integer, String> entry : uidMap.entrySet()) {
			int index = entry.getKey();
			String uid = entry.getValue();

			boolean exists = existingMails != null && existingMails.stream().anyMatch(m -> uid.equals(m.getUidl()));

			if (!exists) {
				System.out.println("📩 Đang tải mail index " + index + " UIDL=" + uid);
				MailMessage msg = readEmail(index);
				if (msg != null) {
					msg.setUidl(uid);

					newMails.add(msg);
				}
			} else {
				System.out.println("⏭ Bỏ qua mail UIDL=" + uid + " (đã có)");
			}
		}

		return newMails;
	}

	public MailMessage readEmail(int index) throws IOException {
		send("RETR " + index);
		String line;
		String from = "", to = "", subject = "", date = "";
		StringBuilder rawMessage = new StringBuilder();

		while ((line = in.readLine()) != null && !line.equals(".")) {
			rawMessage.append(line).append("\r\n");

			if (line.startsWith("From:"))
				from = line.substring(5).trim();
			else if (line.startsWith("To:"))
				to = line.substring(3).trim();
			else if (line.startsWith("Subject:"))
				subject = decodeMimeHeader(line.substring(8).trim());
			else if (line.startsWith("Date:"))
				date = line.substring(5).trim();
		}

		String message = rawMessage.toString();
		String body = extractBody(message);

		return new MailMessage(from, to, subject, body, date);
	}

	
	private String extractBody(String message) {
	    String[] lines = message.split("\r\n");
	    StringBuilder body = new StringBuilder();

	    String boundary = null;
	    String encoding = "7bit";
	    boolean inBody = false;
	    boolean isTextPlainPart = false;
	    boolean isMultipart = false;

	    for (String line : lines) {
	        String lower = line.toLowerCase();

	        if (lower.startsWith("content-type: multipart/")) {
	            isMultipart = true;
	            int idx = lower.indexOf("boundary=");
	            if (idx != -1) {
	                boundary = line.substring(idx + 9).replaceAll("\"", "").trim();
	            }
	            continue;
	        }

	        if (lower.startsWith("content-type:") && lower.contains("text/plain")) {
	            isTextPlainPart = true;
	            continue;
	        }

	        if (lower.startsWith("content-transfer-encoding:")) {
	            encoding = line.split(":", 2)[1].trim().toLowerCase();
	            continue;
	        }

	        if (line.isEmpty() && isTextPlainPart && !inBody) {
	            inBody = true;
	            continue;
	        }

	        if (isMultipart && boundary != null && line.startsWith("--" + boundary)) {
	            if (inBody) break;
	            continue;
	        }

	        if (inBody) {
	            body.append(line).append("\n");
	        }
	    }

	    String rawBody = body.toString().trim();

	    if (rawBody.isEmpty() && !isMultipart) {
	        int idx = message.indexOf("\r\n\r\n");
	        if (idx != -1 && idx + 4 < message.length()) {
	            rawBody = message.substring(idx + 4).trim();
	        }
	    }

	    String decodedBody = decodeBodyByEncoding(rawBody, encoding);
	    return decodedBody.isEmpty() ? "(Không có nội dung)" : decodedBody;
	}


	
	private String decodeBodyByEncoding(String body, String encoding) {
		try {
			switch (encoding) {
			case "base64":
				byte[] decodedBytes = Base64.getMimeDecoder().decode(body);
				return new String(decodedBytes, StandardCharsets.UTF_8);

			case "quoted-printable":
				QuotedPrintableCodec codec = new QuotedPrintableCodec("UTF-8");
				return codec.decode(body);

			default:
				return body;
			}
		} catch (Exception e) {
			e.printStackTrace();
			return body;
		}
	}

	public String decodeMimeHeader(String text) {
		if (text == null)
			return "";
		try {
			Pattern pattern = Pattern.compile("=\\?([^?]+)\\?([BQ])\\?([^?]+)\\?=");
			Matcher matcher = pattern.matcher(text);
			StringBuffer decoded = new StringBuffer();

			while (matcher.find()) {
				String charset = matcher.group(1);
				String encoding = matcher.group(2);
				String encodedText = matcher.group(3);
				byte[] bytes;

				if (encoding.equalsIgnoreCase("B")) {
					bytes = Base64.getDecoder().decode(encodedText);
				} else {
					String qp = encodedText.replace('_', ' ');
					ByteArrayOutputStream bos = new ByteArrayOutputStream();

					for (int i = 0; i < qp.length(); i++) {
						char c = qp.charAt(i);
						if (c == '=') {
							if (i + 2 < qp.length()) {
								String hex = qp.substring(i + 1, i + 3);
								bos.write(Integer.parseInt(hex, 16));
								i += 2;
							}
						} else {
							bos.write((byte) c);
						}
					}
					bytes = bos.toByteArray();
				}

				matcher.appendReplacement(decoded, new String(bytes, charset));
			}

			matcher.appendTail(decoded);
			return decoded.toString();

		} catch (Exception e) {
			e.printStackTrace();
			return text; 
		}
	}

	public void disconnect() throws IOException {
		send("QUIT");
		System.out.println("POP3: " + read());
		in.close();
		out.close();
		socket.close();
	}

	private String read() throws IOException {
		String line = in.readLine();
		System.out.println("POP3: " + line);
		return line;
	}


	public boolean deleteEmailByUID(String uidToDelete) throws IOException {
		send("UIDL");

		String line;
		Map<Integer, String> uidMap = new HashMap<>();

		while ((line = in.readLine()) != null && !line.equals(".")) {
			String[] parts = line.split(" ");
			if (parts.length >= 2) {
				int index = Integer.parseInt(parts[0]);
				String uid = parts[1];
				uidMap.put(index, uid);
			}
		}

		Integer indexToDelete = null;
		for (Map.Entry<Integer, String> entry : uidMap.entrySet()) {
			if (entry.getValue().equals(uidToDelete)) {
				indexToDelete = entry.getKey();
				break;
			}
		}

		if (indexToDelete == null) {
			System.out.println("❌ Không tìm thấy email có UID: " + uidToDelete);
			return false;
		}

		send("DELE " + indexToDelete);

		String response = in.readLine();
		if (response.startsWith("+OK")) {
			System.out.println("✅ Đã đánh dấu xóa email UID=" + uidToDelete + " (index=" + indexToDelete + ")");
			return true;
		} else {
			System.out.println("⚠️ Lỗi khi xóa email UID=" + uidToDelete + ": " + response);
			return false;
		}
	}

}