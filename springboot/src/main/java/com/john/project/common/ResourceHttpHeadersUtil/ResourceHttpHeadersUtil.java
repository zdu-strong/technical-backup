package com.john.project.common.ResourceHttpHeadersUtil;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.TimeUnit;

import cn.hutool.core.util.HexUtil;
import cn.hutool.core.util.ObjectUtil;
import org.apache.tika.Tika;
import org.jinq.orm.stream.JinqStream;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.ContentDisposition.Builder;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRange;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.MimeTypeUtils;
import org.springframework.web.server.ResponseStatusException;
import com.google.common.collect.Lists;
import com.john.project.common.StorageResource.SequenceResource;
import com.john.project.common.storage.Storage;
import cn.hutool.core.text.StrFormatter;
import jakarta.servlet.http.HttpServletRequest;
import lombok.SneakyThrows;

@Component
public class ResourceHttpHeadersUtil {

    @Autowired
    private Storage storage;

    private final String boundary = MimeTypeUtils.generateMultipartBoundaryString();
    private final Tika tika = new Tika();

    @SneakyThrows
    public void setContentRangeIfNeed(HttpServletRequest request, HttpHeaders httpHeaders) {
        var rangeList = this.getRangeList(request);
        if (ObjectUtil.equals(rangeList.size(), 1)) {
            var totalContentLength = this.storage.getResourceFromRequest(request).contentLength();
            var range = JinqStream.from(rangeList).getOnlyValue();
            var start = range.getRangeStart(totalContentLength);
            var end = range.getRangeEnd(totalContentLength);
            httpHeaders.set(HttpHeaders.CONTENT_RANGE, getContentRange(start, end, totalContentLength));
        }
    }

    public void setETag(HttpServletRequest request, HttpHeaders httpHeaders) {
        var eTag = StrFormatter.format("\"{}\"",
                HexUtil.encodeHexStr(
                        this.storage.getRelativePathFromRequest(request).getBytes(StandardCharsets.UTF_8)));
        httpHeaders
                .setETag(eTag);
    }

    public void setCacheControl(HttpHeaders httpHeaders) {
        httpHeaders.setCacheControl(CacheControl.maxAge(7, TimeUnit.DAYS).cachePublic().immutable().noTransform());
    }

    @SneakyThrows
    public void setContentType(HttpServletRequest request, HttpHeaders httpHeaders) {
        var rangeList = this.getRangeList(request);
        if (rangeList.size() > 1) {
            httpHeaders.setContentType(MediaType.parseMediaType("multipart/byteranges; boundary=" + this.boundary));
            return;
        }

        var resource = this.storage.getResourceFromRequest(request);
        if (resource instanceof ByteArrayResource) {
            httpHeaders.setContentType(MediaType.APPLICATION_JSON);
        } else {
            String fileName = this.storage.getFileNameFromRequest(request);
            httpHeaders.setContentType(MediaType.parseMediaType(this.tika.detect(fileName)));
        }
    }

    @SneakyThrows
    public void setContentLength(HttpServletRequest request, HttpHeaders httpHeaders) {
        var totalContentLength = this.storage.getResourceFromRequest(request).contentLength();
        var rangeList = this.getRangeList(request);
        if (rangeList.size() > 1) {
            long contentLength = this.getResourceByRangeFromRequest(request).contentLength();
            httpHeaders.setContentLength(contentLength);
        } else if (ObjectUtil.equals(rangeList.size(), 1)) {
            var range = JinqStream.from(rangeList).getOnlyValue();
            var start = range.getRangeStart(totalContentLength);
            var end = range.getRangeEnd(totalContentLength);
            httpHeaders.setContentLength(end - start + 1);
        } else {
            httpHeaders.setContentLength(totalContentLength);
        }
    }

    @SneakyThrows
    public void setContentDisposition(HttpServletRequest request, HttpHeaders httpHeaders,
                                      Builder contentDispositionBuilder) {
        String fileName = this.storage.getFileNameFromRequest(request);
        ContentDisposition contentDisposition = contentDispositionBuilder.filename(fileName, StandardCharsets.UTF_8)
                .build();
        httpHeaders.setContentDisposition(contentDisposition);
    }

    public List<HttpRange> getRangeList(HttpServletRequest request) {
        var tempHttpHeaders = new HttpHeaders();
        tempHttpHeaders.set(HttpHeaders.RANGE, request.getHeader(HttpHeaders.RANGE));
        return tempHttpHeaders.getRange();
    }

    @SneakyThrows
    public Resource getResourceByRangeFromRequest(HttpServletRequest request) {
        var totalContentLength = this.storage.getResourceFromRequest(request).contentLength();
        var rangeList = this.getRangeList(request);
        if (rangeList.size() > 1) {
            String fileName = this.storage.getFileNameFromRequest(request);
            MediaType mediaType = MediaType.parseMediaType(this.tika.detect(fileName));
            var resourceListOne = JinqStream.from(rangeList).selectAllList(range -> {
                var start = range.getRangeStart(totalContentLength);
                var end = range.getRangeEnd(totalContentLength);
                var resourceTwo = this.storage.getResourceFromRequest(request, start, end - start + 1);
                var textContentBuilder = new StringBuilder();
                textContentBuilder.append("\n");
                textContentBuilder.append("--" + this.boundary);
                textContentBuilder.append("\n");
                textContentBuilder.append(HttpHeaders.CONTENT_TYPE);
                textContentBuilder.append(": ");
                textContentBuilder.append(mediaType.toString());
                textContentBuilder.append("\n");
                textContentBuilder.append(HttpHeaders.CONTENT_RANGE);
                textContentBuilder.append(": ");
                textContentBuilder.append(getContentRange(start, end, totalContentLength));
                textContentBuilder.append("\n");
                textContentBuilder.append("\n");
                var resourceOne = new ByteArrayResource(
                        textContentBuilder.toString().getBytes(StandardCharsets.UTF_8));
                return Lists.newArrayList(resourceOne, resourceTwo);
            }).toList();
            var resourceListTwo = new ArrayList<Resource>();
            resourceListTwo.addAll(resourceListOne);
            var textContentOfEnd = "\n--" + this.boundary + "--\n";
            resourceListTwo.add(new ByteArrayResource(textContentOfEnd.getBytes(StandardCharsets.UTF_8)));
            return new SequenceResource(fileName, resourceListTwo);
        } else if (ObjectUtil.equals(rangeList.size(), 1)) {
            var range = JinqStream.from(rangeList).getOnlyValue();
            var start = range.getRangeStart(totalContentLength);
            var end = range.getRangeEnd(totalContentLength);
            return this.storage.getResourceFromRequest(request, start, end - start + 1);
        } else {
            return this.storage.getResourceFromRequest(request);
        }
    }

    @SneakyThrows
    public void checkIsCorrectRangeIfNeed(HttpServletRequest request) {
        List<HttpRange> rangeList;
        try {
            rangeList = this.getRangeList(request);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.REQUESTED_RANGE_NOT_SATISFIABLE, e.getMessage());
        }

        if (!rangeList.isEmpty()) {
            var totalContentLength = this.storage.getResourceFromRequest(request).contentLength();
            for (var range : rangeList) {
                var start = range.getRangeStart(totalContentLength);
                var end = range.getRangeEnd(totalContentLength);
                if (start > totalContentLength || end > totalContentLength) {
                    throw new ResponseStatusException(HttpStatus.REQUESTED_RANGE_NOT_SATISFIABLE,
                            HttpStatus.REQUESTED_RANGE_NOT_SATISFIABLE.getReasonPhrase());
                }
                if (ObjectUtil.equals(totalContentLength, 0)) {
                    if (!ObjectUtil.equals(end, -1)) {
                        throw new ResponseStatusException(HttpStatus.REQUESTED_RANGE_NOT_SATISFIABLE,
                                HttpStatus.REQUESTED_RANGE_NOT_SATISFIABLE.getReasonPhrase());
                    }
                } else {
                    if (end < start) {
                        throw new ResponseStatusException(HttpStatus.REQUESTED_RANGE_NOT_SATISFIABLE,
                                HttpStatus.REQUESTED_RANGE_NOT_SATISFIABLE.getReasonPhrase());
                    }
                }
            }
        }
    }

    private String getContentRange(long start, long end, long totalContentLength) {
        return StrFormatter.format("bytes {}-{}/{}", start, Optional.of(end).filter(s -> s >= 0).map(String::valueOf).orElse("*"), totalContentLength);
    }
}
