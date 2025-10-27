package controller.LoginAndController;

import java.io.IOException;
import java.util.List;

import controller.MainController;
import controller.Common.CommonController;
import controller.SMTP_POP3_Client.GmailPOP3Client;
import controller.SMTP_POP3_Client.GmailSMTPClient;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;
import model.MailMessage;
import model.User;

public class LoginController {

	@FXML
	private ImageView img;

	@FXML
	private PasswordField password;

	@FXML
	private TextField email;

	private GmailSMTPClient smtpClient;

	private GmailPOP3Client pop3Client;

	@FXML
	public void exit(MouseEvent event) {
		Stage stage = (Stage) img.getScene().getWindow();
		stage.close();
	}

	private CommonController commonController = new CommonController();;

	@FXML
	void submit(MouseEvent event) throws IOException, InterruptedException {
		if (email.getText() != null && password.getText() != null && !email.getText().isEmpty()
				&& !password.getText().isEmpty()) {
			if (!commonController.isValidEmail(email.getText())) {
				commonController.alertInfo(Alert.AlertType.WARNING, "Lỗi!", "Email không đúng định dạng!");
			} else {
				User userRequest = new User();
				userRequest.setEmail(email.getText());
				userRequest.setPassword(password.getText());

				pop3Client = GmailPOP3Client.getInstance();
				smtpClient = GmailSMTPClient.getInstance();

				Boolean smBoolean = smtpClient.authenticate(userRequest.getEmail(), userRequest.getPassword());

				Boolean popBoolean = pop3Client.authenticate(userRequest.getEmail(), userRequest.getPassword());

				System.out.println("SMTP aut : " + smBoolean + " POP: aut: " + popBoolean);

				if (smBoolean && popBoolean) {
					List<MailMessage> mails = pop3Client.listEmails(null);

					commonController.alertInfo(AlertType.CONFIRMATION, "Success!!!!", "Bạn đã đăng nhập thành công");

					MainController mainController = commonController.loaderToResource(event, "MainView")
							.getController();

					mainController.setUser(userRequest, mails);
				} else {
					commonController.alertInfo(AlertType.WARNING, "Cảnh báo!!!!",
							"Thông tin đăng nhập không chính xác!");
				}
			}
		} else {
			commonController.alertInfo(Alert.AlertType.WARNING, "Cảnh báo!", "Vui lòng nhập đầy đủ thông tin!");
			clean();
		}
	}

	void clean() {
		email.setText(null);
		password.setText(null);
	}
}
