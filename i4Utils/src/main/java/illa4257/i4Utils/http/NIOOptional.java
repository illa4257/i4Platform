package illa4257.i4Utils.http;

import illa4257.i4Utils.logger.i4Logger;

import javax.net.ssl.SSLEngine;
import javax.net.ssl.SSLParameters;
import java.util.function.BiConsumer;
import java.util.function.Function;

public class NIOOptional {
    public static final i4Logger L = new i4Logger("NIOOptional").registerHandler(i4Logger.INSTANCE);

    private static final BiConsumer<SSLParameters, String[]> setApplicationProtocols;
    private static final Function<SSLEngine, String> getApplicationProtocol;

    static {
        Function<SSLEngine, String> bakeEngineS = ignored -> "";
        BiConsumer<SSLParameters, String[]> bakeParamsSA = (ignored1, ignored2) -> {};
        try {
            SSLParameters.class.getMethod("setApplicationProtocols", String[].class);
            //noinspection Since15
            bakeEngineS = SSLEngine::getApplicationProtocol;
            //noinspection Since15
            bakeParamsSA = SSLParameters::setApplicationProtocols;
        } catch (final Throwable e) {
            L.w("javax.net.ssl.SSLParameters#setApplicationProtocols(String[]) is not supported.");
            L.e(e);
        }
        getApplicationProtocol = bakeEngineS;
        setApplicationProtocols = bakeParamsSA;
    }

    public static String getApplicationProtocol(final SSLEngine engine) {
        return getApplicationProtocol.apply(engine);
    }

    public static void setApplicationProtocols(final SSLParameters parameters, final String[] protocols) {
        setApplicationProtocols.accept(parameters, protocols);
    }
}