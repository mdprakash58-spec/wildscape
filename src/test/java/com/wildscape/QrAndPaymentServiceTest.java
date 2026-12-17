package com.wildscape;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.Result;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QrAndPaymentServiceTest {
    private final QrCodeService qrService = new QrCodeService();

    @Test
    void generatesValidScannableUpiQrWithExactAmountAndRecipient() throws Exception {
        String uri = qrService.buildUpiUri(
            "7760939288-z969@ybl",
            "WildScape",
            new BigDecimal("3600.0"),
            "WS42",
            "WildScape Booking #42"
        );

        assertTrue(uri.startsWith("upi://pay?pa=7760939288-z969@ybl"));
        assertTrue(uri.contains("&am=3600.00&"));
        assertTrue(uri.contains("&cu=INR"));

        String dataUri = qrService.generatePngDataUri(uri, 280);
        assertTrue(dataUri.startsWith("data:image/png;base64,"));

        byte[] pngBytes = Base64.getDecoder().decode(dataUri.substring("data:image/png;base64,".length()));
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(pngBytes));
        BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(new BufferedImageLuminanceSource(image)));
        Result decoded = new MultiFormatReader().decode(bitmap);

        assertEquals(uri, decoded.getText());
    }
}
