package com.wildscape;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

@Service
public class QrCodeService {
    public String buildUpiUri(String upiId, String payeeName, BigDecimal amount, String txnRef, String note) {
        String formattedAmount = amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
        return "upi://pay?pa=" + upiId.trim()
            + "&pn=" + encodeParam(payeeName)
            + "&am=" + formattedAmount
            + "&cu=INR"
            + "&tr=" + encodeParam(txnRef)
            + "&tn=" + encodeParam(note);
    }

    public String generatePngDataUri(String payload, int size) {
        try {
            Map<EncodeHintType, Object> hints = Map.of(
                EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M,
                EncodeHintType.MARGIN, 2,
                EncodeHintType.CHARACTER_SET, StandardCharsets.UTF_8.name()
            );
            BitMatrix matrix = new QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, size, size, hints);
            BufferedImage image = MatrixToImageWriter.toBufferedImage(matrix);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(image, "PNG", baos);
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(baos.toByteArray());
        } catch (WriterException | IOException ex) {
            throw new IllegalStateException("Could not generate UPI QR code.", ex);
        }
    }

    private static String encodeParam(String value) {
        return URLEncoder.encode(value == null ? "" : value.trim(), StandardCharsets.UTF_8).replace("+", "%20");
    }
}
