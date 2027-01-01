package example;

import com.oracle.bmc.ClientConfiguration;
import com.oracle.bmc.common.ClientBuilderBase;

import java.lang.reflect.Field;

/**
 * Reads the configuration of a client builder of the OCI SDK, which is a protected field.
 */
public final class ClientSettings {

    private ClientSettings() {
    }

    public static ClientConfiguration of(ClientBuilderBase<?, ?> builder) throws ReflectiveOperationException {
        Field field = ClientBuilderBase.class.getDeclaredField("configuration");
        field.setAccessible(true);
        return (ClientConfiguration) field.get(builder);
    }
}
