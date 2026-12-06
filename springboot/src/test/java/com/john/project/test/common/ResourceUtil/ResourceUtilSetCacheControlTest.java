package com.john.project.test.common.ResourceUtil;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpHeaders;

import com.john.project.test.common.BaseTest.BaseTest;

public class ResourceUtilSetCacheControlTest extends BaseTest {

    private HttpHeaders httpHeaders;

    @Test
    public void test() {
        this.resourceHttpHeadersUtil.setCacheControl(httpHeaders);
        assertEquals("max-age=604800, no-transform, public, immutable", this.httpHeaders.getCacheControl());
    }

    @BeforeEach
    public void beforeEach() {
        this.httpHeaders = new HttpHeaders();
        var storageFileModel = this.storage
                .storageResource(new ClassPathResource("image/default.jpg"));
        this.request.setRequestURI(storageFileModel.getRelativeUrl());
    }
}
