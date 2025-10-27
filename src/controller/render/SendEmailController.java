package controller.render;

import java.io.IOException;
import java.util.function.Consumer;

import controller.Common.CommonController;
import controller.SMTP_POP3_Client.GmailSMTPClient;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseEvent;
import model.MailMessage;
import model.User;

public class SendEmailController {

	@FXML
	private TextArea bodyArea;

	@FXML
	private TextField subjectField;

	@FXML
	private TextField toField;

	private CommonController commonController = new CommonController();

	private User user;

	private Consumer<MailMessage> checkCallBackSendResult;

	private GmailSMTPClient smtpClient;

	public void setcheckCallBackSendResult(Consumer<MailMessage> handler) {
		this.checkCallBackSendResult = handler;
	}

	@FXML
	void sendSubmit(MouseEvent event) throws IOException {
		if (toField.getText() != null && subjectField.getText() != null && bodyArea.getText() != null
				&& !toField.getText().isEmpty() && !bodyArea.getText().isEmpty() && !subjectField.getText().isEmpty()) {

			if (commonController.isValidEmail(toField.getText())) {
				MailMessage sendEmailMessage = new MailMessage();

				sendEmailMessage.setFrom(user.getEmail());
				sendEmailMessage.setTo(toField.getText());
				sendEmailMessage.setBody(bodyArea.getText());
				sendEmailMessage.setSubject(subjectField.getText());

				smtpClient = GmailSMTPClient.getInstance();

				if (smtpClient.sendEmail(sendEmailMessage)) {
					// load to default
					if (checkCallBackSendResult != null) {
						checkCallBackSendResult.accept(sendEmailMessage);
					}
				} else {
					if (checkCallBackSendResult != null) {
						checkCallBackSendResult.accept(null);
					}
					commonController.alertInfo(AlertType.WARNING, "Can't send email", "Đã có lỗi trong khi gửi email");
				}
			} else {
				commonController.alertInfo(Alert.AlertType.WARNING, "Lỗi!", "Email không đúng định dạng!");
			}
		} else {
			commonController.alertInfo(Alert.AlertType.WARNING, "Cảnh báo!", "Vui lòng nhập đầy đủ thông tin!");
		}
	}

	@FXML
	void exitSendEmail(MouseEvent event) {
		if (checkCallBackSendResult != null) {
			// just test to back
			MailMessage test = new MailMessage();
			checkCallBackSendResult.accept(test);
		}
	}

	public void setUser(User user) {
		this.user = user;
	}

}
