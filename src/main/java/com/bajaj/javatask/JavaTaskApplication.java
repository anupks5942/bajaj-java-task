package com.bajaj.javatask;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.*;
import org.springframework.web.client.HttpClientErrorException;
import java.util.Map;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.type.TypeReference;

@SpringBootApplication
public class JavaTaskApplication {

	public static void main(String[] args) {
		SpringApplication.run(JavaTaskApplication.class, args);
	}

	@Bean
	public RestTemplate restTemplate() {
		return new RestTemplate();
	}

	@Bean
	public CommandLineRunner commandLineRunner(RestTemplate restTemplate) {
		return args -> {    
			// Step 1: Generate webhook
			HttpHeaders headers1 = new HttpHeaders();
			headers1.setContentType(MediaType.APPLICATION_JSON);

			Map<String, String> requestBody = Map.of(
				"name", "Anup Kumar Soni",
				"regNo", "0537CS221021",
				"email", "anupsoni404@gmail.com"
			);

			HttpEntity<Map<String, String>> entity1 = new HttpEntity<>(requestBody, headers1);

			ResponseEntity<String> response1;
			try {
				response1 = restTemplate.exchange(
					"https://bfhldevapigw.healthrx.co.in/hiring/generateWebhook/JAVA",
					HttpMethod.POST,
					entity1,
					String.class
				);
			} catch (HttpClientErrorException e) {
				response1 = ResponseEntity.status(e.getStatusCode()).body(e.getResponseBodyAsString());
			} catch (Exception e) {
				response1 = ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Unexpected error: " + e.getMessage());
			}

			if (response1.getStatusCode() == HttpStatus.OK) {
				ObjectMapper objectMapper = new ObjectMapper();
				Map<String, String> responseBody = objectMapper.readValue(response1.getBody(), new TypeReference<Map<String, String>>() {});
				System.out.println("Full Response Body: " + responseBody);
				String webhookUrl = responseBody.get("webhook");
				String accessToken = responseBody.get("accessToken");
				System.out.println("Webhook URL: " + webhookUrl);
				System.out.println("Access Token: " + accessToken);

				if (webhookUrl != null && accessToken != null) {
					// Step 2: Prepare the final SQL query (for Question 1, odd regNo)
					String finalQuery = """
						SELECT p.AMOUNT AS SALARY,
						       CONCAT(e.FIRST_NAME, ' ', e.LAST_NAME) AS NAME,
						       TIMESTAMPDIFF(YEAR, e.DOB, CURDATE()) AS AGE,
						       d.DEPARTMENT_NAME
						FROM PAYMENTS p
						INNER JOIN EMPLOYEE e ON p.EMP_ID = e.EMP_ID
						INNER JOIN DEPARTMENT d ON e.DEPARTMENT = d.DEPARTMENT_ID
						WHERE DAY(p.PAYMENT_TIME) != 1
						AND p.AMOUNT = (SELECT MAX(AMOUNT) FROM PAYMENTS WHERE DAY(PAYMENT_TIME) != 1)
						""";

					// Step 3: Submit the solution to the webhook
					HttpHeaders headers2 = new HttpHeaders();
					headers2.setContentType(MediaType.APPLICATION_JSON);
					headers2.set("Authorization", accessToken);

					Map<String, String> submitBody = Map.of("finalQuery", finalQuery);

					HttpEntity<Map<String, String>> entity2 = new HttpEntity<>(submitBody, headers2);

					ResponseEntity<String> response2;
					try {
						response2 = restTemplate.exchange(
							webhookUrl,
							HttpMethod.POST,
							entity2,
							String.class
						);
					} catch (HttpClientErrorException e) {
						System.err.println("Submission error details: " + e.getResponseBodyAsString());
						response2 = ResponseEntity.status(e.getStatusCode()).body(e.getResponseBodyAsString());
					} catch (Exception e) {
						System.err.println("Unexpected submission error: " + e.getMessage());
						response2 = ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Unexpected error: " + e.getMessage());
					}

					System.out.println("Submission response: " + response2.getStatusCode() + " - " + response2.getBody());
				} else {
					System.err.println("Missing webhook URL or accessToken in response");
				}
			} else {
				System.err.println("Failed to generate webhook: " + response1.getStatusCode());
			}
		};
	}
}
