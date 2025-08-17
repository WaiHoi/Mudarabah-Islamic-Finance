package restaurantanalyzer;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import restaurantanalyzer.model.RestaurantAnalysisResult;
import restaurantanalyzer.service.RestaurantAnalysisService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

// REST Controller for restaurant analysis operations
@RestController
@RequestMapping("/restaurantAnalyzer")
@CrossOrigin(origins = "*")
@Tag(name = "RestaurantAnalyzer", description = "API for analyzing restaurants from Google Maps URLs")
public class MudarabahController {

    // Service for performing restaurant analysis operations
    @Autowired
    private RestaurantAnalysisService restaurantAnalysisService;

    // Analyzes a restaurant from a Google Maps URL
    @PostMapping("/analyze")
    @Operation(
            summary = "Analyze Restaurant",
            description = "Performs comprehensive analysis of a restaurant including halal status and chef complexity evaluation"
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            description = "Document processing request with URLs for different document types",
            required = true,
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = RestaurantAnalysisResult.class),
                    examples = {
                            @ExampleObject(
                                    name = "Restaurant Analysis Example",
                                    description = "Perform Restaurant Analysis On Google Maps Link",
                                    value = """
                                    {
                                      "googleMapsLink": "https://maps.app.goo.gl/FLyAdNmyTmTv2n556"
                                    }
                                    """
                            )
                    }
            )
    )
    @ApiResponses(value = {
            @ApiResponse(
                    responseCode = "200",
                    description = "Analysis completed successfully",
                    content = @Content(schema = @Schema(implementation = RestaurantAnalysisResult.class),
                            examples = {@ExampleObject(
                                    name = "Successful OCR Response",
                                    description = "Sample successful response for EKTP OCR",
                                    value = """
                                            {
                                                      "success": true,
                                                      "message": "Restaurant analysis completed successfully",
                                                      "timestamp": "2025-08-17T18:59:13.648258613",
                                                      "restaurantInfo": {
                                                        "placeId": "ChIJU56TdawCai4RtEI1q6TeMjY",
                                                        "name": "Cita Rasa Medan - Palem, Mie Sop, Emie dan Nasi Lemak Khas Medan",
                                                        "formattedAddress": "Ruko taman Palem Lestari, Jl. Taman Palem Lestari No.1 Blok A37, RT.01/RW.13, Cengkareng Bar., Kecamatan Cengkareng, Kota Jakarta Barat, Daerah Khusus Ibukota Jakarta 11730, Indonesia",
                                                        "rating": 4.6,
                                                        "userRatingsTotal": 1874,
                                                        "openingHours": [
                                                          "Monday: 6:30 AM – 8:00 PM",
                                                          "Tuesday: 6:30 AM – 8:00 PM",
                                                          "Wednesday: 6:30 AM – 8:00 PM",
                                                          "Thursday: 6:30 AM – 8:00 PM",
                                                          "Friday: 6:30 AM – 8:00 PM",
                                                          "Saturday: 6:30 AM – 8:00 PM",
                                                          "Sunday: 6:30 AM – 8:00 PM"
                                                        ],
                                                        "priceLevel": 2,
                                                        "website": "",
                                                        "phoneNumber": "(021) 55957038",
                                                        "editorialSummary": "Casual hub serving a broad menu of classic Medanese dishes, including noodle soups, rice & tofu.",
                                                        "reviews": [
                                                          {
                                                            "text": "I love to eat in cita rasa medan as the taste is very delicious.  this is truly obe of the best medan cuisin in Jakarta.",
                                                            "rating": 5,
                                                            "author": "Bukit Lim",
                                                            "time": "5 months ago"
                                                          },
                                                          {
                                                            "text": "A normal neighborhood restaurant offering Medanese Cuisine. Their food’s taste is consistently decent and the price is not too bad.",
                                                            "rating": 4,
                                                            "author": "Noah Adrianus Saputra",
                                                            "time": "4 weeks ago"
                                                          },
                                                          {
                                                            "text": "Cita Rasa Medan's Mie Sop is the best in the area. Super fragrant, with the aroma of white pepper, cloves and star anise. Served in a small bowl but quite filling. The price is still reasonable. Weekend morning & lunch time is usually the busiest.",
                                                            "rating": 4,
                                                            "author": "Hans Jonathan",
                                                            "time": "a year ago"
                                                          },
                                                          {
                                                            "text": "The food is good, 5 star review maybe. Im just trying ti get the discount",
                                                            "rating": 5,
                                                            "author": "kenny pratama",
                                                            "time": "4 months ago"
                                                          },
                                                          {
                                                            "text": "Mie Sop is good and tasty, the price also affordable. Next time would like try Nasi Lemak or Lontong Sayur 👍🏻",
                                                            "rating": 5,
                                                            "author": "Hendri Lee",
                                                            "time": "10 months ago"
                                                          }
                                                        ]
                                                      },
                                                      "halalAnalysis": {
                                                        "cuisine": "Medanese (Indonesian)",
                                                        "explanation": "AI Analysis (Confidence: LOW): While the restaurant serves classic Medanese cuisine, which often has halal options, there's no definitive statement in the provided text regarding halal certification or the exclusion of pork products.  The reviews focus on taste, price, and general experience without addressing halal status.  Therefore, we cannot conclusively determine whether the restaurant is halal or serves pork.  Further investigation is needed. Evidence: No explicit mentions of halal, pork, or related terms. Dishes mentioned (Mie Sop, Nasi Lemak, Lontong Sayur) are commonly found in both halal and non-halal versions.",
                                                        "confidence": "LOW",
                                                        "halal": false
                                                      },
                                                      "generatedReportPath": null,
                                                      "chefEvaluation": {
                                                        "overallComplexity": "** Medium\\n**SCORE:** 6.0\\n**CHEF_LEVEL:** Junior Chef/Sous Chef\\n**CONFIDENCE:** HIGH\\n**SKILLS:** Broth making, Spice blending, Noodle cooking, Rice cooking, Meat preparation (likely chicken, beef, and/or seafood), Vegetable preparation, Sauce making, Portion control, Inventory management, Basic kitchen management\\n**COMPLEX_DISHES:** Mie Sop, Nasi Lemak, Lontong Sayur\\n**TECHNIQUES:** Aromatic spice blending, Broth simmering, Rice steaming,  Potentially stir-frying (depending on specific Medan dishes),  Potentially braising (for certain meat dishes)\\n**KITCHEN_DEMANDS:** Standard commercial kitchen setup with stoves, ovens, rice cookers, stockpots, and refrigeration.  Likely requires a spice grinder or mortar and pestle.\\n**SUMMARY:** Working at 'Cita Rasa Medan' demonstrates a chef's proficiency in preparing classic Medanese cuisine.  While the restaurant is casual, the highlighted dishes like Mie Sop, Nasi Lemak, and Lontong Sayur require a good understanding of spice blending, broth development, and the balanced flavors characteristic of this regional cuisine.  The chef would gain experience in consistent execution, portion control, and managing a moderate volume of orders, especially during peak hours.  The consistently positive customer reviews regarding the flavor profile suggest a strong foundation in traditional cooking methods and flavor balancing.  While not haute cuisine, this experience showcases a practical skillset suitable for a junior chef or sous chef role, especially in Southeast Asian cuisine. The chef would likely not have been challenged with highly complex or innovative techniques, but the experience provides a solid base in traditional cooking and efficient kitchen operations.  The absence of any mention of specialized equipment or dietary accommodations suggests a focus on core culinary skills rather than advanced or specialized culinary practices. The chef’s experience here would translate well to other casual dining establishments or kitchens specializing in Southeast Asian cuisine.",
                                                        "complexityScore": 5,
                                                        "skillsRequired": [
                                                          "** Broth making",
                                                          "Spice blending",
                                                          "Noodle cooking",
                                                          "Rice cooking",
                                                          "Meat preparation (likely chicken",
                                                          "beef",
                                                          "and/or seafood)",
                                                          "Vegetable preparation",
                                                          "Sauce making",
                                                          "Portion control",
                                                          "Inventory management",
                                                          "Basic kitchen management\\n**COMPLEX_DISHES:** Mie Sop",
                                                          "Nasi Lemak",
                                                          "Lontong Sayur\\n**TECHNIQUES:** Aromatic spice blending",
                                                          "Broth simmering",
                                                          "Rice steaming",
                                                          "Potentially stir-frying (depending on specific Medan dishes)",
                                                          "Potentially braising (for certain meat dishes)\\n**KITCHEN_DEMANDS:** Standard commercial kitchen setup with stoves",
                                                          "ovens",
                                                          "rice cookers",
                                                          "stockpots",
                                                          "and refrigeration.  Likely requires a spice grinder or mortar and pestle.\\n**SUMMARY:** Working at 'Cita Rasa Medan' demonstrates a chef's proficiency in preparing classic Medanese cuisine.  While the restaurant is casual",
                                                          "the highlighted dishes like Mie Sop",
                                                          "Nasi Lemak",
                                                          "and Lontong Sayur require a good understanding of spice blending",
                                                          "broth development",
                                                          "and the balanced flavors characteristic of this regional cuisine.  The chef would gain experience in consistent execution",
                                                          "portion control",
                                                          "and managing a moderate volume of orders",
                                                          "especially during peak hours.  The consistently positive customer reviews regarding the flavor profile suggest a strong foundation in traditional cooking methods and flavor balancing.  While not haute cuisine",
                                                          "this experience showcases a practical skillset suitable for a junior chef or sous chef role",
                                                          "especially in Southeast Asian cuisine. The chef would likely not have been challenged with highly complex or innovative techniques",
                                                          "but the experience provides a solid base in traditional cooking and efficient kitchen operations.  The absence of any mention of specialized equipment or dietary accommodations suggests a focus on core culinary skills rather than advanced or specialized culinary practices. The chef’s experience here would translate well to other casual dining establishments or kitchens specializing in Southeast Asian cuisine."
                                                        ],
                                                        "complexDishes": [
                                                          "** Mie Sop",
                                                          "Nasi Lemak",
                                                          "Lontong Sayur\\n**TECHNIQUES:** Aromatic spice blending",
                                                          "Broth simmering",
                                                          "Rice steaming",
                                                          "Potentially stir-frying (depending on specific Medan dishes)",
                                                          "Potentially braising (for certain meat dishes)\\n**KITCHEN_DEMANDS:** Standard commercial kitchen setup with stoves",
                                                          "ovens",
                                                          "rice cookers",
                                                          "stockpots",
                                                          "and refrigeration.  Likely requires a spice grinder or mortar and pestle.\\n**SUMMARY:** Working at 'Cita Rasa Medan' demonstrates a chef's proficiency in preparing classic Medanese cuisine.  While the restaurant is casual",
                                                          "the highlighted dishes like Mie Sop",
                                                          "Nasi Lemak",
                                                          "and Lontong Sayur require a good understanding of spice blending",
                                                          "broth development",
                                                          "and the balanced flavors characteristic of this regional cuisine.  The chef would gain experience in consistent execution",
                                                          "portion control",
                                                          "and managing a moderate volume of orders",
                                                          "especially during peak hours.  The consistently positive customer reviews regarding the flavor profile suggest a strong foundation in traditional cooking methods and flavor balancing.  While not haute cuisine",
                                                          "this experience showcases a practical skillset suitable for a junior chef or sous chef role",
                                                          "especially in Southeast Asian cuisine. The chef would likely not have been challenged with highly complex or innovative techniques",
                                                          "but the experience provides a solid base in traditional cooking and efficient kitchen operations.  The absence of any mention of specialized equipment or dietary accommodations suggests a focus on core culinary skills rather than advanced or specialized culinary practices. The chef’s experience here would translate well to other casual dining establishments or kitchens specializing in Southeast Asian cuisine."
                                                        ],
                                                        "cookingTechniques": [
                                                          "** Aromatic spice blending",
                                                          "Broth simmering",
                                                          "Rice steaming",
                                                          "Potentially stir-frying (depending on specific Medan dishes)",
                                                          "Potentially braising (for certain meat dishes)\\n**KITCHEN_DEMANDS:** Standard commercial kitchen setup with stoves",
                                                          "ovens",
                                                          "rice cookers",
                                                          "stockpots",
                                                          "and refrigeration.  Likely requires a spice grinder or mortar and pestle.\\n**SUMMARY:** Working at 'Cita Rasa Medan' demonstrates a chef's proficiency in preparing classic Medanese cuisine.  While the restaurant is casual",
                                                          "the highlighted dishes like Mie Sop",
                                                          "Nasi Lemak",
                                                          "and Lontong Sayur require a good understanding of spice blending",
                                                          "broth development",
                                                          "and the balanced flavors characteristic of this regional cuisine.  The chef would gain experience in consistent execution",
                                                          "portion control",
                                                          "and managing a moderate volume of orders",
                                                          "especially during peak hours.  The consistently positive customer reviews regarding the flavor profile suggest a strong foundation in traditional cooking methods and flavor balancing.  While not haute cuisine",
                                                          "this experience showcases a practical skillset suitable for a junior chef or sous chef role",
                                                          "especially in Southeast Asian cuisine. The chef would likely not have been challenged with highly complex or innovative techniques",
                                                          "but the experience provides a solid base in traditional cooking and efficient kitchen operations.  The absence of any mention of specialized equipment or dietary accommodations suggests a focus on core culinary skills rather than advanced or specialized culinary practices. The chef’s experience here would translate well to other casual dining establishments or kitchens specializing in Southeast Asian cuisine."
                                                        ],
                                                        "kitchenDemands": "** Standard commercial kitchen setup with stoves, ovens, rice cookers, stockpots, and refrigeration.  Likely requires a spice grinder or mortar and pestle.\\n**SUMMARY:** Working at 'Cita Rasa Medan' demonstrates a chef's proficiency in preparing classic Medanese cuisine.  While the restaurant is casual, the highlighted dishes like Mie Sop, Nasi Lemak, and Lontong Sayur require a good understanding of spice blending, broth development, and the balanced flavors characteristic of this regional cuisine.  The chef would gain experience in consistent execution, portion control, and managing a moderate volume of orders, especially during peak hours.  The consistently positive customer reviews regarding the flavor profile suggest a strong foundation in traditional cooking methods and flavor balancing.  While not haute cuisine, this experience showcases a practical skillset suitable for a junior chef or sous chef role, especially in Southeast Asian cuisine. The chef would likely not have been challenged with highly complex or innovative techniques, but the experience provides a solid base in traditional cooking and efficient kitchen operations.  The absence of any mention of specialized equipment or dietary accommodations suggests a focus on core culinary skills rather than advanced or specialized culinary practices. The chef’s experience here would translate well to other casual dining establishments or kitchens specializing in Southeast Asian cuisine.",
                                                        "chefLevelRequired": "** Junior Chef/Sous Chef\\n**CONFIDENCE:** HIGH\\n**SKILLS:** Broth making, Spice blending, Noodle cooking, Rice cooking, Meat preparation (likely chicken, beef, and/or seafood), Vegetable preparation, Sauce making, Portion control, Inventory management, Basic kitchen management\\n**COMPLEX_DISHES:** Mie Sop, Nasi Lemak, Lontong Sayur\\n**TECHNIQUES:** Aromatic spice blending, Broth simmering, Rice steaming,  Potentially stir-frying (depending on specific Medan dishes),  Potentially braising (for certain meat dishes)\\n**KITCHEN_DEMANDS:** Standard commercial kitchen setup with stoves, ovens, rice cookers, stockpots, and refrigeration.  Likely requires a spice grinder or mortar and pestle.\\n**SUMMARY:** Working at 'Cita Rasa Medan' demonstrates a chef's proficiency in preparing classic Medanese cuisine.  While the restaurant is casual, the highlighted dishes like Mie Sop, Nasi Lemak, and Lontong Sayur require a good understanding of spice blending, broth development, and the balanced flavors characteristic of this regional cuisine.  The chef would gain experience in consistent execution, portion control, and managing a moderate volume of orders, especially during peak hours.  The consistently positive customer reviews regarding the flavor profile suggest a strong foundation in traditional cooking methods and flavor balancing.  While not haute cuisine, this experience showcases a practical skillset suitable for a junior chef or sous chef role, especially in Southeast Asian cuisine. The chef would likely not have been challenged with highly complex or innovative techniques, but the experience provides a solid base in traditional cooking and efficient kitchen operations.  The absence of any mention of specialized equipment or dietary accommodations suggests a focus on core culinary skills rather than advanced or specialized culinary practices. The chef’s experience here would translate well to other casual dining establishments or kitchens specializing in Southeast Asian cuisine.",
                                                        "evaluationSummary": "** Working at 'Cita Rasa Medan' demonstrates a chef's proficiency in preparing classic Medanese cuisine.  While the restaurant is casual, the highlighted dishes like Mie Sop, Nasi Lemak, and Lontong Sayur require a good understanding of spice blending, broth development, and the balanced flavors characteristic of this regional cuisine.  The chef would gain experience in consistent execution, portion control, and managing a moderate volume of orders, especially during peak hours.  The consistently positive customer reviews regarding the flavor profile suggest a strong foundation in traditional cooking methods and flavor balancing.  While not haute cuisine, this experience showcases a practical skillset suitable for a junior chef or sous chef role, especially in Southeast Asian cuisine. The chef would likely not have been challenged with highly complex or innovative techniques, but the experience provides a solid base in traditional cooking and efficient kitchen operations.  The absence of any mention of specialized equipment or dietary accommodations suggests a focus on core culinary skills rather than advanced or specialized culinary practices. The chef’s experience here would translate well to other casual dining establishments or kitchens specializing in Southeast Asian cuisine.",
                                                        "confidence": "** HIGH\\n**SKILLS:** Broth making, Spice blending, Noodle cooking, Rice cooking, Meat preparation (likely chicken, beef, and/or seafood), Vegetable preparation, Sauce making, Portion control, Inventory management, Basic kitchen management\\n**COMPLEX_DISHES:** Mie Sop, Nasi Lemak, Lontong Sayur\\n**TECHNIQUES:** Aromatic spice blending, Broth simmering, Rice steaming,  Potentially stir-frying (depending on specific Medan dishes),  Potentially braising (for certain meat dishes)\\n**KITCHEN_DEMANDS:** Standard commercial kitchen setup with stoves, ovens, rice cookers, stockpots, and refrigeration.  Likely requires a spice grinder or mortar and pestle.\\n**SUMMARY:** Working at 'Cita Rasa Medan' demonstrates a chef's proficiency in preparing classic Medanese cuisine.  While the restaurant is casual, the highlighted dishes like Mie Sop, Nasi Lemak, and Lontong Sayur require a good understanding of spice blending, broth development, and the balanced flavors characteristic of this regional cuisine.  The chef would gain experience in consistent execution, portion control, and managing a moderate volume of orders, especially during peak hours.  The consistently positive customer reviews regarding the flavor profile suggest a strong foundation in traditional cooking methods and flavor balancing.  While not haute cuisine, this experience showcases a practical skillset suitable for a junior chef or sous chef role, especially in Southeast Asian cuisine. The chef would likely not have been challenged with highly complex or innovative techniques, but the experience provides a solid base in traditional cooking and efficient kitchen operations.  The absence of any mention of specialized equipment or dietary accommodations suggests a focus on core culinary skills rather than advanced or specialized culinary practices. The chef’s experience here would translate well to other casual dining establishments or kitchens specializing in Southeast Asian cuisine."
                                                      }
                                                    }
                                    """
                            )}
                    )
            ),
            @ApiResponse(
                    responseCode = "400",
                    description = "Invalid request - missing or invalid Google Maps URL",
                    content = @Content(schema = @Schema(implementation = RestaurantAnalysisResult.class),
                            examples = {@ExampleObject(
                                    name = "Failed Location Analyzer Response",
                                    description = "Missing or invalid Google Maps URL",
                                    value = """
                                            {
                                                      "success": false,
                                                      "message": "Google Maps URL is required",
                                                      "timestamp": "2025-08-17T19:00:36.846281723",
                                                      "restaurantInfo": null,
                                                      "halalAnalysis": null,
                                                      "generatedReportPath": null,
                                                      "chefEvaluation": null
                                            }
                                    """
                            )}
                    )
            ),
            @ApiResponse(
                    responseCode = "500",
                    description = "Internal server error during analysis",
                    content = @Content(schema = @Schema(implementation = RestaurantAnalysisResult.class),
                            examples = {@ExampleObject(
                                    name = "Failed Location Analyzer Response",
                                    description = "Missing or invalid Google Maps URL",
                                    value = """
                                            {
                                                      "error": "INTERNAL_ERROR",
                                                      "message": "An unexpected error occurred. Please try again later.",
                                                      "status": 500,
                                                      "timestamp": 1755457584238
                                            }
                                    """
                            )}
                    )
            )
    })
    public ResponseEntity<RestaurantAnalysisResult> analyzeRestaurant(
            @Parameter(description = "Restaurant analysis request containing Google Maps URL", required = true)
            @RequestBody RestaurantAnalysisRequest request) {
        try {
            System.out.println("🔍 Received restaurant analysis request");

            String googleMapsUrl = request.getGoogleMapsLink();
            if (googleMapsUrl == null || googleMapsUrl.trim().isEmpty()) {
                RestaurantAnalysisResult errorResult = new RestaurantAnalysisResult();
                errorResult.setSuccess(false);
                errorResult.setMessage("Google Maps URL is required");
                return ResponseEntity.badRequest().body(errorResult);
            }

            System.out.println("📋 Processing URL: " + googleMapsUrl);

            RestaurantAnalysisResult result = restaurantAnalysisService.analyzeRestaurant(googleMapsUrl);

            if (result.isSuccess()) {
                System.out.println("✅ Analysis completed successfully");
                return ResponseEntity.ok(result);
            } else {
                System.err.println("❌ Analysis failed: " + result.getMessage());
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(result);
            }

        } catch (Exception e) {
            System.err.println("❌ Controller error: " + e.getMessage());
            e.printStackTrace();

            RestaurantAnalysisResult errorResult = new RestaurantAnalysisResult();
            errorResult.setSuccess(false);
            errorResult.setMessage("Internal server error: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResult);
        }
    }

    // Health check endpoint to verify API availability
    @GetMapping("/health")
    @Operation(
            summary = "Health Check",
            description = "Verifies that the Restaurant Analyzer API is running and available"
    )
    @ApiResponse(
            responseCode = "200",
            description = "API is running successfully",
            content = @Content(schema = @Schema(implementation = String.class))
    )
    public ResponseEntity<String> healthCheck() {
        return ResponseEntity.ok("Restaurant Analyzer API is running");
    }
}