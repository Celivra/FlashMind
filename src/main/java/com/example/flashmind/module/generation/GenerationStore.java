package com.example.flashmind.module.generation;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Repository
class GenerationStore {
    private final Path root;
    private final ObjectMapper mapper;

    GenerationStore(@Value("${generation.directory:${user.home}/.flashmind/generations}") String directory,
                    ObjectMapper mapper) {
        this.root = Path.of(directory);
        this.mapper = mapper;
    }

    private Path folder(String owner) {
        return root.resolve(java.util.HexFormat.of().formatHex(owner.getBytes(UTF_8)));
    }

    Generation get(String owner, UUID id) {
        Path path = folder(owner).resolve(id + ".json");
        if (Files.notExists(path)) throw new ResponseStatusException(NOT_FOUND, "生成记录不存在");
        return mapper.readValue(path.toFile(), Generation.class);
    }

    Generation put(String owner, Generation record) throws IOException {
        Path dir = Files.createDirectories(folder(owner));
        Path temp = Files.createTempFile(dir, "draft-", ".tmp");
        try {
            mapper.writeValue(temp.toFile(), record);
            Files.move(temp, dir.resolve(record.id() + ".json"),
                    StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            return record;
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    List<Generation.Summary> history(String owner, int page, int size) throws IOException {
        Path dir = folder(owner);
        if (Files.notExists(dir)) return List.of();
        try (var paths = Files.list(dir)) {
            return paths.filter(p -> p.toString().endsWith(".json"))
                    .map(p -> mapper.readValue(p.toFile(), Generation.class).summary())
                    .sorted(Comparator.comparing(Generation.Summary::createdAt).reversed()
                            .thenComparing(Generation.Summary::id))
                    .skip((long) page * size).limit(size).toList();
        }
    }
}
