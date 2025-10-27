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

import controller.Common.CommonController;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Label;
import javafx.scene.control.OverrunStyle;
import javafx.scene.input.MouseEvent;
import javafx.scene.text.Text;
import model.MailMessage;

public class nodeMailReceiveAndSendController implements Initializable {

	@FXML
	private Label ToOrReceive_Email;

	@FXML
	private Label contentNode;

	private MailMessage mailMessage;

	@FXML
	private Text timeSend;

	public Consumer<Boolean> setVisibleViewMail;
	
	public Consumer<Boolean> setDelete;
	
	private CommonController commonController=new CommonController();

	public void setVisibleView(Consumer<Boolean> handler) {
		this.setVisibleViewMail = handler;
	}
	
	public void setDelete(Consumer<Boolean> handler) {
		this.setDelete = handler;
	}

	@FXML
	void clieckAllViewMail(MouseEvent event) {
		if (setVisibleViewMail != null) {
			setVisibleViewMail.accept(true);
		}
	}

	public void setUpMailMessage(MailMessage mailMessage) {
		this.mailMessage = mailMessage;

		ToOrReceive_Email.setText(mailMessage.getFrom());

		contentNode.setText(mailMessage.getSubject() + " - " + mailMessage.getBody());
		
		
		setTime(mailMessage);
	}

	@FXML
	void onDelete(MouseEvent event) {
		event.consume();
		
		commonController.alertConfirm("Xóa email",
				"Bạn có chắc muốn xóa email này hay không?", confirmed -> {
					if (confirmed) {
						Platform.runLater(() -> {
							if(setDelete!=null) {
								setDelete.accept(confirmed);
							}
						});

					} 
				});
	}

	@Override
	public void initialize(URL arg0, ResourceBundle arg1) {
		
		ToOrReceive_Email.setTextOverrun(OverrunStyle.ELLIPSIS);
		ToOrReceive_Email.setEllipsisString("...");
		ToOrReceive_Email.setMaxWidth(110); 
		ToOrReceive_Email.setWrapText(false);
		
		contentNode.setTextOverrun(OverrunStyle.ELLIPSIS);
		contentNode.setEllipsisString("...");
		contentNode.setMaxWidth(200); 
		contentNode.setWrapText(false);

	}
	
	private void setTime(MailMessage mailMessage) {
	    String rawDate = mailMessage.getDate();
	    if (rawDate == null || rawDate.isEmpty()) {
	        timeSend.setText("Không rõ thời gian");
	        return;
	    }

	    rawDate = rawDate.replaceAll("\\s*\\(.*\\)$", "").trim();

	    String formatted = rawDate; // fallback nếu lỗi parse
	    try {
	        ZonedDateTime zonedTime;

	        try {
	            DateTimeFormatter inputFormatter = DateTimeFormatter.ofPattern(
	                "EEE, dd MMM yyyy HH:mm:ss Z", Locale.ENGLISH);
	            zonedTime = ZonedDateTime.parse(rawDate, inputFormatter);
	        } catch (DateTimeParseException e1) {
	            DateTimeFormatter altFormatter = DateTimeFormatter.ofPattern(
	                "dd MMM yyyy HH:mm:ss Z", Locale.ENGLISH);
	            zonedTime = ZonedDateTime.parse(rawDate, altFormatter);
	        }

	        ZonedDateTime vnTime = zonedTime.withZoneSameInstant(ZoneId.of("Asia/Ho_Chi_Minh"));

	        DateTimeFormatter outputFormatter = DateTimeFormatter.ofPattern("HH:mm:ss dd/MM/yyyy");
	        formatted = vnTime.format(outputFormatter);

	    } catch (Exception e2) {
	        try {
	            rawDate = rawDate
	                .replace("Th1", "Jan").replace("Th2", "Feb").replace("Th3", "Mar")
	                .replace("Th4", "Apr").replace("Th5", "May").replace("Th6", "Jun")
	                .replace("Th7", "Jul").replace("Th8", "Aug").replace("Th9", "Sep")
	                .replace("Th10", "Oct").replace("Th11", "Nov").replace("Th12", "Dec")
	                .replace("T.2", "Mon").replace("T.3", "Tue").replace("T.4", "Wed")
	                .replace("T.5", "Thu").replace("T.6", "Fri").replace("T.7", "Sat")
	                .replace("CN", "Sun");

	            DateTimeFormatter vnFormatter = DateTimeFormatter.ofPattern(
	                "HH:mm, EEE, dd MMM, yyyy", Locale.ENGLISH);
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
