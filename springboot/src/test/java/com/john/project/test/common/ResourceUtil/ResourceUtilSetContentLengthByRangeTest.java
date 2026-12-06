package com.john.project.test.common.ResourceUtil;

import static org.junit.jupiter.api.Assertions.assertEquals;

import lombok.SneakyThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpHeaders;
import com.john.project.test.common.BaseTest.BaseTest;

public class ResourceUtilSetContentLengthByRangeTest extends BaseTest {

    private HttpHeaders httpHeaders;

    @Test
    @SneakyThrows
    public void test() {
        this.resourceHttpHeadersUtil.setContentLength(request, httpHeaders);
        assertEquals(101, this.httpHeaders.getContentLength());
    }

    @BeforeEach
    public void beforeEach() {
        this.httpHeaders = new HttpHeaders();
        var resource = new ClassPathResource("image/default.jpg");
        var storageFileModel = this.storage.storageResource(resource);
        this.request.setRequestURI(storageFileModel.getRelativeUrl());
        this.request.addHeader(HttpHeaders.RANGE, "bytes= 0-100");
    }
}
