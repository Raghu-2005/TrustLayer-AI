package com.atvp.auth.application.command;

import com.atvp.auth.application.dto.MfaEnrollment;
import com.atvp.auth.application.port.MfaSecretCipher;
import com.atvp.auth.application.port.TotpVerifier;
import com.atvp.auth.application.port.UserRepository;
import com.atvp.kernel.exception.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EnableMfaHandler {

    private final UserRepository userRepository;
    private final TotpVerifier totpVerifier;
    private final MfaSecretCipher mfaSecretCipher;

    EnableMfaHandler(UserRepository userRepository, TotpVerifier totpVerifier, MfaSecretCipher mfaSecretCipher) {
        this.userRepository = userRepository;
        this.totpVerifier = totpVerifier;
        this.mfaSecretCipher = mfaSecretCipher;
    }

    @Transactional
    public MfaEnrollment handle(EnableMfaCommand command) {
        var user = userRepository.findById(command.userId())
                .orElseThrow(() -> NotFoundException.of("User", command.userId()));

        String secret = totpVerifier.generateSecret();
        user.beginMfaEnrollment(mfaSecretCipher.encrypt(secret));
        userRepository.save(user);

        return new MfaEnrollment(secret, totpVerifier.buildOtpAuthUri(secret, user.email()));
    }
}
