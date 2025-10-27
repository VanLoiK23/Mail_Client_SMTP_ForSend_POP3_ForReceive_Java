package controller.render;

import java.net.URL;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.function.Consumer;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Label;
import javafx.scene.input.MouseEvent;
import javafx.scene.text.Text;
import model.MailMessage;

public class ViewEmailController implements Initializable {

	@FXML
	private Label content;

	@FXML
	private Text emailSender;

	@FXML
	private Label subject;

	@FXML
	private Text timeSend;

	private MailMessage mailMessage;

	@FXML
	private Text indentifyTypeMail;

	private Consumer<Boolean> checkCallBackViewEmail;

	public void setcheckCallBackViewEmail(Consumer<Boolean> handler) {
		this.checkCallBackViewEmail = handler;
	}

	@FXML
	void exitSendEmail(MouseEvent event) {
		if (checkCallBackViewEmail != null) {
			checkCallBackViewEmail.accept(true);
		}
	}

	public void setEmailReceive(MailMessage mailMessage) {
		indentifyTypeMail.setText("Hộp thư đến");
		emailSender.setText(mailMessage.getFrom());

		this.mailMessage = mailMessage;

		subject.setText(mailMessage.getSubject());
		content.setText(mailMessage.getBody());

		setTime(mailMessage);

	}

	@Override
	public void initialize(URL arg0, ResourceBundle arg1) {
		content.setMaxWidth(300);
		content.setWrapText(true);

		subject.setMaxWidth(250);
		subject.setWrapText(true);
	}

	private void setTime(MailMessage mailMessage) {
		String rawDate = mailMessage.getDate();
		if (rawDate == null || rawDate.isEmpty()) {
			timeSend.setText("Không rõ thời gian");
			return;
		}

		rawDate = rawDate.replaceAll("\\s*\\(.*\\)$", "").trim();

		String formatted = rawDate;
		try {
			ZonedDateTime zonedTime;

			try {
				DateTimeFormatter inputFormatter = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy HH:mm:ss Z",
						Locale.ENGLISH);
				zonedTime = ZonedDateTime.parse(rawDate, inputFormatter);
			} catch (DateTimeParseException e1) {
				DateTimeFormatter altFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm:ss Z", Locale.ENGLISH);
				zonedTime = ZonedDateTime.parse(rawDate, altFormatter);
			}

			ZonedDateTime vnTime = zonedTime.withZoneSameInstant(ZoneId.of("Asia/Ho_Chi_Minh"));

			DateTimeFormatter outputFormatter = DateTimeFormatter.ofPattern("HH:mm:ss dd/MM/yyyy");
			formatted = vnTime.format(outputFormatter);

		} catch (Exception e2) {
			try {
				rawDate = rawDate.replace("Th1", "Jan").replace("Th2", "Feb").replace("Th3", "Mar")
						.replace("Th4", "Apr").replace("Th5", "May").replace("Th6", "Jun").replace("Th7", "Jul")
						.replace("Th8", "Aug").replace("Th9", "Sep").replace("Th10", "Oct").replace("Th11", "Nov")
						.replace("Th12", "Dec").replace("T.2", "Mon").replace("T.3", "Tue").replace("T.4", "Wed")
						.replace("T.5", "Thu").replace("T.6", "Fri").replace("T.7", "Sat").replace("CN", "Sun");

				DateTimeFormatter vnFormatter = DateTimeFormatter.ofPattern("HH:mm, EEE, dd MMM, yyyy", Locale.ENGLISH);
				LocalDateTime localTime = LocalDateTime.parse(rawDate, vnFormatter);

				DateTimeFormatter outputFormatter = DateTimeFormatter.ofPattern("HH:mm:ss dd/MM/yyyy");
				formatted = localTime.format(outputFormatter);
			} catch (Exception ignored) {
				formatted = rawDate;
			}
		}

		timeSend.setText(formatted);
	}

}
