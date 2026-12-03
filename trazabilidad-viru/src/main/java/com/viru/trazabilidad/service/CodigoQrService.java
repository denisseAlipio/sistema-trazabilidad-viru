package com.viru.trazabilidad.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.oned.Code128Writer;
import com.google.zxing.qrcode.QRCodeWriter;
import com.viru.trazabilidad.exception.ReglaNegocioException;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import org.springframework.stereotype.Service;

/**
 * Dibuja el codigo de trazabilidad como QR y codigo de barras en PNG
 * (CU-04, paso 6) con la libreria ZXing. La imagen no se guarda.
 */
@Service
public class CodigoQrService {

    /**
     * Dibuja el codigo como QR (CU-04, paso 6).
     * @param codigo codigo de trazabilidad (por ejemplo, CJ-7KQ2M9XA)
     * @return imagen PNG en bytes
     */
    public byte[] generarQR(String codigo) {
        try {
            BitMatrix matriz = new QRCodeWriter().encode(codigo, BarcodeFormat.QR_CODE, 300, 300);
            return aPng(matriz);
        } catch (WriterException | IOException e) {
            throw new ReglaNegocioException("No se pudo generar la imagen del código QR.");
        }
    }

    /**
     * Dibuja el codigo como codigo de barras (Code 128).
     * @param codigo codigo de trazabilidad
     * @return imagen PNG en bytes
     */
    public byte[] generarBarras(String codigo) {
        try {
            BitMatrix matriz = new Code128Writer().encode(codigo, BarcodeFormat.CODE_128, 420, 90);
            return aPng(matriz);
        } catch (IllegalArgumentException | IOException e) {
            throw new ReglaNegocioException("No se pudo generar la imagen del código de barras.");
        }
    }

    /**
     * Convierte la matriz de puntos blancos y negros en una imagen PNG.
     * @param matriz matriz generada por ZXing
     * @return imagen PNG en bytes
     */
    private byte[] aPng(BitMatrix matriz) throws IOException {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        MatrixToImageWriter.writeToStream(matriz, "PNG", salida);
        return salida.toByteArray();
    }
}
