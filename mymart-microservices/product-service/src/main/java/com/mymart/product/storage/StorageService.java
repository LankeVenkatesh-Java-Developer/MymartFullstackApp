package com.mymart.product.storage;

import org.springframework.web.multipart.MultipartFile;

public interface StorageService {

    String upload(MultipartFile file, String directory) throws Exception;

    String getPublicUrl(String key);

    void delete(String key) throws Exception;
}
