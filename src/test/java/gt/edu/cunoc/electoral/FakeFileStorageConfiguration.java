package gt.edu.cunoc.electoral;

import gt.edu.cunoc.electoral.partidos.core.exception.StorageUnavailableException;
import gt.edu.cunoc.electoral.partidos.core.port.out.IFileStorage;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

// Almacenamiento de objetos exclusivamente para las pruebas de integración.
@TestConfiguration(proxyBeanMethods = false)
public class FakeFileStorageConfiguration {
    @Bean
    @Primary
    IFileStorage fakeFileStorage() {
        return new IFileStorage() {
            private final Map<String, byte[]> objects = new ConcurrentHashMap<>();

            @Override
            public void put(String key, byte[] bytes, String contentType) {
                objects.put(key, bytes.clone());
            }

            @Override
            public byte[] get(String key) {
                byte[] bytes = objects.get(key);
                if (bytes == null) {
                    throw new StorageUnavailableException();
                }
                return bytes.clone();
            }

            @Override
            public void delete(String key) {
                objects.remove(key);
            }
        };
    }
}
