 package config;
 
import com.google.auth.oauth2.GoogleCredentials;

import com.google.firebase.FirebaseApp;

import com.google.firebase.FirebaseOptions;
 
import java.io.FileInputStream;

import java.io.IOException;
 
public class FirebaseConfig {
 
    private static boolean initialized = false;
 
    public static synchronized void initialize()

            throws IOException {
 
        if (initialized) {

            return;

        }
 
        if (!FirebaseApp.getApps().isEmpty()) {

            initialized = true;

            return;

        }
 
        FileInputStream serviceAccount =

                new FileInputStream(

                        "firebase-service-account.json"

                );
 
        FirebaseOptions options =

                FirebaseOptions.builder()

                        .setCredentials(

                                GoogleCredentials

                                        .fromStream(serviceAccount)

                        )

                        .build();
 
        FirebaseApp.initializeApp(options);
 
        serviceAccount.close();
 
        initialized = true;
 
        System.out.println(

                "Firebase Admin SDK initialized successfully"

        );

    }

}
 