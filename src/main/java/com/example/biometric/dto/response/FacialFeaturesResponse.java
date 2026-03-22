package com.example.biometric.dto.response;

import com.neurotec.biometrics.NGender;

public record FacialFeaturesResponse(short age, NGender gender, short smile, short eyesOpen, short mouthOpen,
                                     short glasses, short darkGlasses) {
}
