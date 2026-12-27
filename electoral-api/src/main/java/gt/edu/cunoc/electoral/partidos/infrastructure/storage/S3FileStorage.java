package gt.edu.cunoc.electoral.partidos.infrastructure.storage;

import gt.edu.cunoc.electoral.configuration.StorageProperties;
import gt.edu.cunoc.electoral.partidos.core.exception.StorageUnavailableException;
import gt.edu.cunoc.electoral.partidos.core.port.out.IFileStorage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.S3Exception;

// Los objetos se sirven exclusivamente por las rutas autorizadas de la API
@Component
@Slf4j
class S3FileStorage implements IFileStorage, ApplicationRunner, AutoCloseable {
    private final S3Client client;
    private final String bucket;

    S3FileStorage(StorageProperties properties) {
        bucket = properties.bucket();
        client = S3Client.builder().endpointOverride(properties.endpoint())
                .region(Region.of(properties.region())).forcePathStyle(properties.pathStyle())
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(properties.accessKey(), properties.secretKey())))
                .overrideConfiguration(calls -> calls.apiCallTimeout(properties.callTimeout())).build();
    }

    @Override
    // Sin S3 el servicio arranca igual: solo fallan las operaciones con archivos
    public void run(ApplicationArguments args) {
        try {
            ensureBucket();
        } catch (SdkException failure) {
            log.warn("No se pudo preparar el bucket S3: {}", failure.getClass().getSimpleName());
        }
    }

    private void ensureBucket() {
        try {
            client.headBucket(b -> b.bucket(bucket));
        } catch (S3Exception failure) {
            if (failure.statusCode() != 404) {
                throw failure;
            }
            client.createBucket(b -> b.bucket(bucket));
        }
    }

    @Override
    public void put(String key, byte[] bytes, String contentType) {
        try {
            client.putObject(b -> b.bucket(bucket).key(key).contentType(contentType), RequestBody.fromBytes(bytes));
        } catch (SdkException failure) {
            log.warn("No se pudo subir un archivo a S3: {}", failure.getClass().getSimpleName());
            throw new StorageUnavailableException();
        }
    }

    @Override
    public byte[] get(String key) {
        try {
            return client.getObjectAsBytes(b -> b.bucket(bucket).key(key)).asByteArray();
        } catch (SdkException failure) {
            log.warn("No se pudo leer un archivo de S3: {}", failure.getClass().getSimpleName());
            throw new StorageUnavailableException();
        }
    }

    @Override
    public void delete(String key) {
        try {
            client.deleteObject(b -> b.bucket(bucket).key(key));
        } catch (SdkException failure) {
            throw new StorageUnavailableException();
        }
    }

    @Override
    public void close() {
        client.close();
    }
}
