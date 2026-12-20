package gt.edu.cunoc.electoral.partidos.core.port.out;

// Almacenamiento externo de objetos privados.
public interface IFileStorage {
    void put(String key, byte[] bytes, String contentType);

    byte[] get(String key);

    void delete(String key);
}
