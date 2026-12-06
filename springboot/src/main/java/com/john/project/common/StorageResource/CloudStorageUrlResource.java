package com.john.project.common.StorageResource;

import java.net.URL;
import org.springframework.core.io.UrlResource;

public class CloudStorageUrlResource extends UrlResource {

	private final long contentLength;

	public CloudStorageUrlResource(URL url, long contentLength) {
		super(url);
		this.contentLength = contentLength;
	}

	@Override
	public long contentLength() {
		return this.contentLength;
	}

}
