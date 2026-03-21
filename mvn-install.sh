mvn install:install-file \
    -Dfile=/home/robson/neurotec_biometric/sdk/Bin/Java/jna.jar \
    -DgroupId=com.sun.jna \
    -DartifactId=jna \
    -Dversion=5.11.0 \
    -Dpackaging=jar

mvn install:install-file \
    -Dfile=/home/robson/neurotec_biometric/sdk/Bin/Java/neurotec-core.jar \
    -DgroupId=com.neurotec \
    -DartifactId=neurotec-core \
    -Dversion=2025.2.0.0 \
    -Dpackaging=jar

mvn install:install-file \
    -Dfile=/home/robson/neurotec_biometric/sdk/Bin/Java/neurotec-licensing.jar \
    -DgroupId=com.neurotec \
    -DartifactId=neurotec-licensing \
    -Dversion=2025.2.0.0 \
    -Dpackaging=jar

mvn install:install-file \
    -Dfile=/home/robson/neurotec_biometric/sdk/Bin/Java/neurotec-biometrics.jar \
    -DgroupId=com.neurotec \
    -DartifactId=neurotec-biometrics \
    -Dversion=2025.2.0.0 \
    -Dpackaging=jar

mvn install:install-file \
    -Dfile=/home/robson/neurotec_biometric/sdk/Bin/Java/neurotec-biometrics-client.jar \
    -DgroupId=com.neurotec \
    -DartifactId=neurotec-biometrics-client \
    -Dversion=2025.2.0.0 \
    -Dpackaging=jar

mvn install:install-file \
    -Dfile=/home/robson/neurotec_biometric/sdk/Bin/Java/neurotec-devices.jar \
    -DgroupId=com.neurotec \
    -DartifactId=neurotec-devices \
    -Dversion=2025.2.0.0 \
    -Dpackaging=jar

mvn install:install-file \
    -Dfile=/home/robson/neurotec_biometric/sdk/Bin/Java/neurotec-media.jar \
    -DgroupId=com.neurotec \
    -DartifactId=neurotec-media \
    -Dversion=2025.2.0.0 \
    -Dpackaging=jar

mvn install:install-file \
    -Dfile=/home/robson/neurotec_biometric/sdk/Bin/Java/neurotec-media-processing.jar \
    -DgroupId=com.neurotec \
    -DartifactId=neurotec-media-processing \
    -Dversion=2025.2.0.0 \
    -Dpackaging=jar