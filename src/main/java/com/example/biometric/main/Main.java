package com.example.biometric.main;

import com.neurotec.licensing.NLicense;
import com.neurotec.licensing.NLicenseManager;
import io.quarkus.runtime.Quarkus;
import io.quarkus.runtime.QuarkusApplication;
import io.quarkus.runtime.annotations.QuarkusMain;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import java.util.List;

@QuarkusMain
public class Main {
    public static void main(String... args) {
        Quarkus.run(MyApp.class, args);
    }

    public static class MyApp implements QuarkusApplication {

        @Inject
        Logger logger;

        @ConfigProperty(name = "biometric.license.enabled", defaultValue = "true")
        boolean licenseEnabled;

        @Override
        public int run(String... args) throws Exception {
            if (licenseEnabled) {
                List<String> licenses = List.of("FaceExtractor", "FaceFastExtractor", "FaceClient");
                System.setProperty("jna.library.path", "/home/robson/neurotec_biometric/sdk/Lib/Linux_x86_64");
                NLicenseManager.setTrialMode(Boolean.TRUE);
                for (String license : licenses) {
                    if (!NLicense.obtain("/local", 5000, license)) {
                        logger.errorf("Could not obtain license: %s", license);
                        System.exit(-1);
                    }
                    logger.infof("Obtained license: %s", license);
                }
            }
            Quarkus.waitForExit();
            return 0;
        }
    }
}