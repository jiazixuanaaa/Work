package com.example.boss.service;

import com.example.boss.dto.BrowserProfileOptionResponse;
import java.util.List;

/**
 * Discovers local browser user-data directories suitable for authorized platform collection.
 */
public interface BrowserProfileDiscoveryService {

    /**
     * Returns readable browser profile roots detected on the current operating system.
     *
     * @return detected profile options ordered by recommendation
     */
    List<BrowserProfileOptionResponse> discover();
}
