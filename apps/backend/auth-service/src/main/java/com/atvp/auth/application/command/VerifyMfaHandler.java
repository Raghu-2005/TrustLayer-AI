package com.atvp.auth.application.command;

import com.atvp.auth.application.port.MfaSecretCipher;
import com.atvp.auth.application.port.TotpVerifier;
import com.atvp.auth.application.port.UserRepository;
import com.atvp.kernel.exception.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VerifyMfaHandler {

    private final UserRepository userRepository;
    private final TotpVerifier totpVerifier;
    private final MfaSecretCipher mfaSecretCipher;

    VerifyMfaHandler(UserRepository userRepository, TotpVerifier totpVerifier, MfaSecretCipher mfaSecretCipher) {
        this.userRepository = userRepository;
        this.totpVerifier = totpVerifier;
        this.mfaSecretCipher = mfaSecretCipher;
    }

    @Transactional
    public void handle(VerifyMfaCommand command) {
        var user = userRepository.findById(command.userId())
                .orElseThrow(() -> NotFoundException.of("User", command.userId()));

        user.confirmMfaEnrollment(encryptedSecret -> {
            String plain = mfaSecretCipher.decrypt(encryptedSecret);
            return totpVerifier.verifyCode(plain, command.code());
        });
        userRepository.save(user);
    }
}
