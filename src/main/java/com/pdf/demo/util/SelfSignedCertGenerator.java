package com.pdf.demo.util;

import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.cert.X509v3CertificateBuilder;
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter;
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.bouncycastle.operator.ContentSigner;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;

import java.math.BigInteger;
import java.security.KeyPair;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

/**
 * Generates a self-signed X.509 certificate at runtime for demo digital signature purposes.
 *
 * <p>In production, replace this with a proper Certificate Authority-issued certificate
 * loaded from a secure KeyStore (PKCS#12 / JKS).
 */
public final class SelfSignedCertGenerator {

    private SelfSignedCertGenerator() {}

    /**
     * Generate a self-signed X.509v3 certificate valid for 1 year.
     *
     * @param keyPair RSA key pair whose public key is embedded in the certificate
     * @return a self-signed {@link X509Certificate}
     * @throws Exception on any cryptographic failure
     */
    public static X509Certificate generate(KeyPair keyPair) throws Exception {
        X500Name subject = new X500Name(
                "CN=Spring Boot PDF Service, O=PDF Demo, L=San Francisco, ST=CA, C=US");

        Instant now    = Instant.now();
        Date notBefore = Date.from(now);
        Date notAfter  = Date.from(now.plus(365, ChronoUnit.DAYS));

        BigInteger serial = new BigInteger(64, new SecureRandom());

        X509v3CertificateBuilder builder = new JcaX509v3CertificateBuilder(
                subject,
                serial,
                notBefore,
                notAfter,
                subject,                   // self-signed → issuer == subject
                keyPair.getPublic()
        );

        ContentSigner signer = new JcaContentSignerBuilder("SHA256withRSA")
                .setProvider(BouncyCastleProvider.PROVIDER_NAME)
                .build(keyPair.getPrivate());

        return new JcaX509CertificateConverter()
                .setProvider(BouncyCastleProvider.PROVIDER_NAME)
                .getCertificate(builder.build(signer));
    }
}
