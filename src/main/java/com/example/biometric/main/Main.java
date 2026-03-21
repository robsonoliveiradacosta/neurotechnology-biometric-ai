package com.example.biometric.main;

import com.neurotec.licensing.NLicense;
import com.neurotec.licensing.NLicenseManager;
import io.quarkus.runtime.Quarkus;
import io.quarkus.runtime.QuarkusApplication;
import io.quarkus.runtime.annotations.QuarkusMain;
import jakarta.inject.Inject;
import org.jboss.logging.Logger;

@QuarkusMain
public class Main {
    public static void main(String... args) {
        Quarkus.run(MyApp.class, args);
    }

    public static class MyApp implements QuarkusApplication {

        @Inject
        Logger logger;

        @Override
        public int run(String... args) throws Exception {
            final String license = "FaceExtractor";
            System.setProperty("jna.library.path", "/home/robson/neurotec_biometric/sdk/Lib/Linux_x86_64");
            NLicenseManager.setTrialMode(Boolean.TRUE);
            if (!NLicense.obtain("/local", 5000, license)) {
                logger.errorf("Could not obtain license: %s", license);
                System.exit(-1);
            }
            logger.infof("Obtained license: %s", license);
            Quarkus.waitForExit();
            return 0;
        }
    }
}