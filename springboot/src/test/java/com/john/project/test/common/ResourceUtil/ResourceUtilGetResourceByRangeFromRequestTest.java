package com.john.project.test.common.ResourceUtil;

import static org.junit.jupiter.api.Assertions.assertEquals;

import lombok.SneakyThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import com.john.project.test.common.BaseTest.BaseTest;

public class ResourceUtilGetResourceByRangeFromRequestTest extends BaseTest {

    @Test
    @SneakyThrows
    public void test() {
        var result = this.resourceHttpHeadersUtil.getResourceByRangeFromRequest(request);
        assertEquals(9287, result.contentLength());
        assertEquals("default.jpg", result.getFilename());
    }

    @BeforeEach
    public void beforeEach() {
        var resource = new ClassPathResource("image/default.jpg");
        var storageFileModel = this.storage.storageResource(resource);
        this.request.setRequestURI(storageFileModel.getRelativeUrl());
    }
}
