package net.lab.service;

import net.lab.dto.TokopediaResponse;
import net.lab.dto.TokopediaProduct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.RestClientException;

import java.util.HashMap;
import java.util.Map;

/**
 * Service to interact with Tokopedia API
 */
@Service
public class TokopediaApiService {

    private static final Logger logger = LoggerFactory.getLogger(TokopediaApiService.class);
    private static final String TOKOPEDIA_API_URL = "https://smu-ahoi-service.n-tco.com/j/tokopedia/search";

    private final RestTemplate restTemplate;

    public TokopediaApiService() {
        this.restTemplate = new RestTemplate();
    }

    /**
     * Search for a product on Tokopedia
     */
    public TokopediaProduct searchProduct(String searchTerm) {
        try {
            logger.info("Searching Tokopedia for: {}", searchTerm);

            // Set up headers
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            // Create request body
            Map<String, String> requestBody = new HashMap<>();
            requestBody.put("productName", searchTerm);

            // Create HTTP entity with headers and body
            HttpEntity<Map<String, String>> request = new HttpEntity<>(requestBody, headers);

            // Make POST request
            ResponseEntity<TokopediaResponse> responseEntity = restTemplate.exchange(
                    TOKOPEDIA_API_URL,
                    HttpMethod.POST,
                    request,
                    TokopediaResponse.class
            );

            TokopediaResponse response = responseEntity.getBody();

            if (response != null && response.isSuccess() &&
                    response.getProducts() != null && !response.getProducts().isEmpty()) {

                // Return the first product found
                TokopediaProduct product = response.getProducts().get(0);
                logger.info("Found product: {} - {}", product.getName(), product.getPrice().getText());
                return product;
            } else {
                logger.warn("No products found for: {}", searchTerm);
                return null;
            }

        } catch (RestClientException e) {
            logger.error("Error calling Tokopedia API for: {}", searchTerm, e);
            return null;
        }
    }
}