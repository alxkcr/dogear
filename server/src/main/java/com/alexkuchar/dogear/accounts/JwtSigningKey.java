package com.alexkuchar.dogear.accounts;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.jwk.RSAKey;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.converter.RsaKeyConverters;

final class JwtSigningKey {

    static final int MIN_KEY_BITS = 2048;

    private JwtSigningKey() {
    }

    static RSAKey from(JwtProperties properties) {
        var privateKey = parse(properties.privateKey(), RsaKeyConverters.pkcs8(),
                "dogear.jwt.private-key must be a PKCS#8 PEM RSA private key");
        var publicKey = parse(properties.publicKey(), RsaKeyConverters.x509(),
                "dogear.jwt.public-key must be an X.509 PEM RSA public key");
        if (publicKey.getModulus().bitLength() < MIN_KEY_BITS) {
            throw new IllegalStateException("dogear.jwt keys must be at least " + MIN_KEY_BITS + " bits");
        }
        if (!belongTogether(privateKey, publicKey)) {
            throw new IllegalStateException("dogear.jwt.public-key does not match dogear.jwt.private-key");
        }
        try {
            return new RSAKey.Builder(publicKey).privateKey(privateKey).keyIDFromThumbprint().build();
        } catch (JOSEException exception) {
            throw new IllegalStateException("dogear.jwt key id could not be derived", exception);
        }
    }

    private static boolean belongTogether(RSAPrivateKey privateKey, RSAPublicKey publicKey) {
        var sameModulus = privateKey.getModulus().equals(publicKey.getModulus());
        if (privateKey instanceof RSAPrivateCrtKey crtKey) {
            return sameModulus && crtKey.getPublicExponent().equals(publicKey.getPublicExponent());
        }
        return sameModulus;
    }

    private static <K> K parse(String pem, Converter<InputStream, K> converter, String error) {
        try {
            var key = converter.convert(new ByteArrayInputStream(unescape(pem).getBytes(StandardCharsets.US_ASCII)));
            if (key == null) {
                throw new IllegalStateException(error);
            }
            return key;
        } catch (RuntimeException exception) {
            throw new IllegalStateException(error);
        }
    }

    private static String unescape(String pem) {
        return pem.strip().replace("\\n", "\n");
    }
}
