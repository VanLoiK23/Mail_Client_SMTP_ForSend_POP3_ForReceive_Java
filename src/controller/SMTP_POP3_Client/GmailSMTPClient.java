package controller.SMTP_POP3_Client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.net.UnknownHostException;
import java.util.Base64;

import javax.net.ssl.SSLSocketFactory;

import model.MailMessage;

public class GmailSMTPClient {
	private static GmailSMTPClient instance;
	private Socket socket;
	private BufferedReader in;
	private PrintWriter out;
	private final String smtpHost = "smtp.gmail.com";
	private final int smtpPort = 465;

	public GmailSMTPClient() {
		try {
			socket = SSLSocketFactory.getDefault().createSocket(smtpHost, smtpPort);
			in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
			out = new PrintWriter(socket.getOutputStream(), true);

//			System.out.println(in.readLine()); // 220 ready to test
		} catch (UnknownHostException e) {
			e.printStackTrace();
		} catch (IOException e) {
			e.printStackTrace();
		}
	}

	// singleton
	public static GmailSMTPClient getInstance() {
	    if (instance == null) {
	        instance = new GmailSMTPClient();
	    }
	    return instance;
	}

	public boolean authenticate(String username, String appPassword) throws IOException {
	    // Hello server
	    System.out.println(read()); // read line 220

	    send("EHLO localhost");
	    String line;
	    while ((line = read()) != null) {
	        // Gmail send some line 250-
	        if (line.startsWith("250 ")) break; // last line "250 OK"
	    }

	    //AUTH LOGIN
	    send("AUTH LOGIN");
	    line = read();
	    if (line == null || !line.startsWith("334")) {
	        System.out.println("❌ AUTH LOGIN bị từ chối: " + line);
	        return false;
	    }

	    // email
	    send(Base64.getEncoder().encodeToString(username.getBytes()));
	    line = read();
	    if (line == null || !line.startsWith("334")) {
	        System.out.println("Email bị từ chối: " + line);
	        return false;
	    }

	    // app password 
	    send(Base64.getEncoder().encodeToString(appPassword.getBytes()));
	    line = read();

	    if (line != null && line.startsWith("235")) {
	        System.out.println("SMTP AUTH thành công!");
	        return true;
	    } else {
	        System.out.println("SMTP AUTH thất bại: " + line);
	        return false;
	    }
	}


	public boolean sendEmail(MailMessage email) throws IOException {
		send("MAIL FROM:<" + email.getFrom() + ">");
		if (!read().startsWith("250"))
			return false;

		send("RCPT TO:<" + email.getTo() + ">");
		if (!read().startsWith("250"))
			return false;

		send("DATA");
		if (!read().startsWith("354"))
			return false;

		out.println("Subject: " + email.getSubject());
		out.println();
		out.println(email.getBody());
		out.println(".");
		out.flush();
		return read().startsWith("250");
	}

	public void disconnect() throws IOException {
		send("QUIT");
		read();
		socket.close();
	}

	private void send(String command) {
		out.println(command);
		out.flush();
	}

	private String read() throws IOException {
		String line = in.readLine();
		System.out.println("SMTP: " + line);
		return line;
	}

	
	
}