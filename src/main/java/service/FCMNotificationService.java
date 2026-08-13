package service;
 
import com.google.firebase.messaging.FirebaseMessaging;

import com.google.firebase.messaging.Message;

import com.google.firebase.messaging.Notification;

import config.FirebaseConfig;
 
public class FCMNotificationService {
 
    public void sendNotification(

            String deviceToken,

            String title,

            String body) {
 
        try {
 
            FirebaseConfig.initialize();
 
            Notification notification =

                    Notification.builder()

                            .setTitle(title)

                            .setBody(body)

                            .build();
 
            Message message =

                    Message.builder()

                            .setToken(deviceToken)

                            .setNotification(notification)

                            .build();
 
            String response =

                    FirebaseMessaging

                            .getInstance()

                            .send(message);
 
            System.out.println(

                    "FCM notification sent successfully"

            );
 
            System.out.println(

                    "FCM response: " + response

            );
 
        } catch (Exception e) {
 
            System.err.println(

                    "Failed to send FCM notification"

            );
 
            e.printStackTrace();

        }

    }

}
 