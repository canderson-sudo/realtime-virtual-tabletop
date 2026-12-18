package org.cheeseboard.asset;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

/** Talks to the Python worker over plain HTTP. */
@Component
public class WorkerClient {

    public record CleanImage(byte[] webp, int width, int height) {}

    private final RestClient http;

    public WorkerClient(@Value("${cheeseboard.worker-url}") String workerUrl) {
        this.http = RestClient.create(workerUrl);
    }

    /** Sends the upload to the worker and gets back a clean WebP picture. */
    public CleanImage cleanImage(byte[] upload, int maxSide) {
        MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
        form.add("file", new ByteArrayResource(upload) {
            @Override
            public String getFilename() {
                return "upload"; // a file part needs some name; the worker ignores it
            }
        });
        try {
            ResponseEntity<byte[]> answer = http.post()
                    .uri("/images?max_side={maxSide}", maxSide)
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(form)
                    .retrieve()
                    .toEntity(byte[].class);
            return new CleanImage(answer.getBody(),
                    Integer.parseInt(answer.getHeaders().getFirst("X-Width")),
                    Integer.parseInt(answer.getHeaders().getFirst("X-Height")));
        } catch (HttpClientErrorException e) {
            // the worker said "bad picture": pass that on to the person who uploaded it
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "the picture was refused");
        }
    }
}
