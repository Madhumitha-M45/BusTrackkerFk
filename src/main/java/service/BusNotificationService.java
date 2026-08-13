package service;
 
import java.util.List;
 
import model.DeviceToken;
 
public class BusNotificationService {
 
    private final DeviceTokenService deviceTokenService =

            new DeviceTokenService();
 
    private final FCMNotificationService fcmService =

            new FCMNotificationService();
 
    public void notifyBusPassengers(

            String busId,

            String title,

            String body) {
 
        List<DeviceToken> passengers =

                deviceTokenService

                        .findActiveByBusId(busId);
 
        System.out.println(

                "Passengers subscribed to "

                        + busId

                        + ": "

                        + passengers.size()

        );
 
        for (DeviceToken passenger : passengers) {
 
            fcmService.sendNotification(

                    passenger.getDeviceToken(),

                    title,

                    body

            );

        }

    }

}
 