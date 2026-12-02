package com.john.project.test.common.Storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import lombok.SneakyThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import com.john.project.test.common.BaseTest.BaseTest;

public class StorageGetResourceUrlFromResourcePathTest extends BaseTest {
    private String resourcePath;

    @Test
    @SneakyThrows
    public void test() {
        String resourceUrl = this.storage.getResourceUrlFromResourcePath(resourcePath);
        assertNotNull(resourceUrl);
        this.request.setRequestURI(resourceUrl);
        assertEquals(9287, this.storage.getResourceFromRequest(request).contentLength());
        assertEquals("default.jpg", this.storage.getResourceFromRequest(request).getFilename());
    }

    @BeforeEach
    public void beforeEach() {
        this.resourcePath = this.storage
                .storageResource(new ClassPathResource("image/default.jpg")).getRelativePath();
    }
}
