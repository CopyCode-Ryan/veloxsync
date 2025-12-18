package tech.coffers.veloxsync.server;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * VeloxSync Server Application.
 * 
 * <p>
 * Main entry point for the VeloxSync data synchronization platform.
 *
 * @author VeloxSync Team
 * @since 1.0.0
 */
@SpringBootApplication
public class VeloxSyncApplication {

    public static void main(String[] args) {
        SpringApplication.run(VeloxSyncApplication.class, args);
    }
}
