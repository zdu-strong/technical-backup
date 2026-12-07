package com.john.project.common.storage;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import com.github.benmanes.caffeine.cache.AsyncLoadingCache;
import com.github.benmanes.caffeine.cache.Caffeine;
import jakarta.servlet.http.HttpServletRequest;
import lombok.SneakyThrows;
import org.apache.commons.lang3.ArrayUtils;
import org.jinq.orm.stream.JinqStream;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import com.google.common.collect.Lists;
import com.john.project.common.StorageResource.RandomAccessFileSystemResource;
import com.john.project.common.StorageResource.RangeFileSystemResource;
import org.springframework.stereotype.Component;

@Component
public abstract class BaseStorageGetResourceForRequest extends BaseStorageDeleteResource {

    private final AsyncLoadingCache<String, Resource> caffeineLoadCacheOfGetResourceFromRequest = Caffeine.newBuilder()
            .executor(Executors.newVirtualThreadPerTaskExecutor())
            .expireAfterWrite(2, TimeUnit.SECONDS)
            .refreshAfterWrite(1, TimeUnit.SECONDS)
            .buildAsync(this::getResourceFromRequestForCache);

    private final AsyncLoadingCache<String, Resource> caffeineLoadCacheOfGetResourceFromRequestForRange = Caffeine.newBuilder()
            .executor(Executors.newVirtualThreadPerTaskExecutor())
            .expireAfterWrite(2, TimeUnit.SECONDS)
            .refreshAfterWrite(1, TimeUnit.SECONDS)
            .buildAsync(this::getResourceFromRequestForRangeForCache);

    /**
     * If it is a directory, return like: JSON.toString(["childFile",
     * "childDirectory"])
     * If it is a directory, return ByteArrayStream, else not.
     *
     * @param request
     * @return
     */
    @SneakyThrows
    public Resource getResourceFromRequest(HttpServletRequest request) {
        String relativePath = this.getRelativePathFromRequest(request);
        return caffeineLoadCacheOfGetResourceFromRequest.get(relativePath).get();
    }

    /**
     * If it is a directory, return like: JSON.toString(["childFile",
     * "childDirectory"])
     * If it is a directory, return ByteArrayStream, else not.
     *
     * @return
     */
    @SneakyThrows
    public Resource getResourceFromRequest(HttpServletRequest request, long startIndex, long rangeContentLength) {
        String relativePath = this.getRelativePathFromRequest(request);
        var cacheKey = this.objectMapper.writeValueAsString(new Object[]{relativePath, startIndex, rangeContentLength});
        return caffeineLoadCacheOfGetResourceFromRequestForRange.get(cacheKey).get();
    }

    private List<String> getChildFileNameListFromDirectory(File file) {
        return Lists.newArrayList(file.listFiles()).stream()
                .map((childFile) -> this.getFileNameFromResource(new FileSystemResource(childFile)))
                .toList();
    }

    private Resource getResourceFromRequestForCache(String relativePath) {
        if (this.cloud.enabled()) {
            return this.cloud.getResource(relativePath);
        }
        var file = new File(this.getRootPath(), relativePath);
        if (file.isDirectory()) {
            var jsonString = this.objectMapper.writeValueAsString(getChildFileNameListFromDirectory(file));
            var jsonBytes = jsonString.getBytes(StandardCharsets.UTF_8);
            return new ByteArrayResource(jsonBytes);
        }
        return new RandomAccessFileSystemResource(file);
    }

    private Resource getResourceFromRequestForRangeForCache(String cacheKey) {
        var jsonNodeTree = this.objectMapper.readTree(cacheKey);
        var relativePath = jsonNodeTree.get(0).asString();
        var startIndex = jsonNodeTree.get(1).asLong();
        var rangeContentLength = jsonNodeTree.get(2).asLong();
        if (this.cloud.enabled()) {
            return this.cloud.getResource(relativePath, startIndex, rangeContentLength);
        }
        var file = new File(this.getRootPath(), relativePath);
        if (file.isDirectory()) {
            var jsonString = this.objectMapper.writeValueAsString(getChildFileNameListFromDirectory(file));
            var jsonBytes = jsonString.getBytes(StandardCharsets.UTF_8);
            var bytes = ArrayUtils.toPrimitive(
                    JinqStream.from(Lists.newArrayList(ArrayUtils.toObject(jsonBytes))).skip(startIndex)
                            .limit(rangeContentLength)
                            .toList().toArray(new Byte[]{}));
            return new ByteArrayResource(bytes);
        }
        return new RangeFileSystemResource(file, startIndex, rangeContentLength);
    }
}
