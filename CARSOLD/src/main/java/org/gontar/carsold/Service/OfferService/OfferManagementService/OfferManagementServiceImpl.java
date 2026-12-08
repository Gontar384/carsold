package org.gontar.carsold.Service.OfferService.OfferManagementService;

import com.google.cloud.storage.*;
import lombok.extern.slf4j.Slf4j;
import org.gontar.carsold.Domain.Entity.Offer.Offer;
import org.gontar.carsold.Domain.Entity.Offer.OfferPhoto;
import org.gontar.carsold.Domain.Entity.User.User;
import org.gontar.carsold.Domain.Model.Offer.OfferWithUserDto;
import org.gontar.carsold.Domain.Model.Offer.PartialOfferDto;
import org.gontar.carsold.Exception.CustomException.*;
import org.gontar.carsold.Repository.OfferRepository;
import org.gontar.carsold.Repository.UserRepository;
import org.gontar.carsold.Service.MyUserDetailsService.MyUserDetailsService;
import org.json.JSONArray;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpMethod;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Slf4j
@Service
public class OfferManagementServiceImpl implements OfferManagementService {

    @Value("${CLOUD_NATURAL_LANGUAGE_API_KEY}")
    private String cloudNaturalLanguageApiKey;

    @Value("${GOOGLE_CLOUD_BUCKET_NAME}")
    private String bucketName;

    @Value("${PLACES_API_KEY}")
    private String placesApiKey;

    private final OfferRepository offerRepository;
    private final UserRepository userRepository;
    private final MyUserDetailsService userDetailsService;
    private final SignedUrlService signedUrlService;
    private final Storage storage;

    public OfferManagementServiceImpl(OfferRepository offerRepository, UserRepository userRepository, MyUserDetailsService userDetailsService, SignedUrlService signedUrlService, Storage storage) {
        this.offerRepository = offerRepository;
        this.userRepository = userRepository;
        this.userDetailsService = userDetailsService;
        this.signedUrlService = signedUrlService;
        this.storage = storage;
    }

    @Override
    public Offer fetchOffer(Long id) {
        Objects.requireNonNull(id, "Id cannot be null");
        return offerRepository.findById(id)
                .orElseThrow(() -> new OfferNotFound("Offer not found"));
    }

    @Override
    public Page<PartialOfferDto> fetchAllUserOffers(int page, int size) {
        User user = userDetailsService.loadUser();
        Pageable pageable = PageRequest.of(Math.max(page, 0), size > 0 ? size : 3);
        Page<Offer> offers = offerRepository.findAllByUserId(user.getId(), pageable);
        return offers.map(this::mapToPartialOfferDto);
    }

    private PartialOfferDto mapToPartialOfferDto(Offer offer) {
        PartialOfferDto dto = new PartialOfferDto();
        dto.setId(offer.getId());
        dto.setTitle(offer.getTitle());
        if (offer.getPhotos() != null && !offer.getPhotos().isEmpty()) {
            dto.setPhotoUrl(
                    offer.getPhotos().stream().findFirst()
                            .map(photo -> signedUrlService.generateSignedUrl(photo.getPhotoUrl()))
                            .orElse(null)
            );
        }
        dto.setPrice(offer.getPrice());
        dto.setCurrency(offer.getCurrency());
        dto.setPower(offer.getPower());
        dto.setCapacity(offer.getCapacity());
        dto.setTransmission(offer.getTransmission());
        dto.setFuel(offer.getFuel());
        dto.setMileage(offer.getMileage());
        dto.setYear(offer.getYear());
        return dto;
    }

    @Override
    public OfferWithUserDto fetchOfferWithUser(Long id) {
        Offer offer = fetchOffer(id);
        User user = offer.getUser();
        OfferWithUserDto offerWithUserDto = new OfferWithUserDto();
        offerWithUserDto.setId(id);
        offerWithUserDto.setTitle(offer.getTitle());
        offerWithUserDto.setBrand(offer.getBrand());
        offerWithUserDto.setModel(offer.getModel());
        offerWithUserDto.setBodyType(offer.getBodyType());
        offerWithUserDto.setYear(offer.getYear());
        offerWithUserDto.setMileage(offer.getMileage());
        offerWithUserDto.setFuel(offer.getFuel());
        offerWithUserDto.setCapacity(offer.getCapacity());
        offerWithUserDto.setPower(offer.getPower());
        offerWithUserDto.setDrive(offer.getDrive());
        offerWithUserDto.setTransmission(offer.getTransmission());
        offerWithUserDto.setColor(offer.getColor());
        offerWithUserDto.setCondition(offer.getCondition());
        offerWithUserDto.setSeats(offer.getSeats());
        offerWithUserDto.setDoors(offer.getDoors());
        offerWithUserDto.setSteeringWheel(offer.getSteeringWheel());
        offerWithUserDto.setCountry(offer.getCountry());
        offerWithUserDto.setVin(offer.getVin());
        offerWithUserDto.setPlate(offer.getPlate());
        offerWithUserDto.setFirstRegistration(offer.getFirstRegistration());
        offerWithUserDto.setDescription(offer.getDescription());
        offerWithUserDto.setPrice(offer.getPrice());
        offerWithUserDto.setCurrency(offer.getCurrency());
        offerWithUserDto.setPhotos(
                offer.getPhotos().stream()
                        .map(photo -> signedUrlService.generateSignedUrl(photo.getPhotoUrl()))
                        .collect(Collectors.toList())
        );
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        offerWithUserDto.setCreatedOn(offer.getCreatedOn().format(formatter));
        offerWithUserDto.setUsername(user.getUsername());
        offerWithUserDto.setProfilePic(signedUrlService.generateSignedUrl(user.getProfilePic()));
        if (user.getContactPublic()) {
            offerWithUserDto.setName(user.getName());
            offerWithUserDto.setPhone(user.getPhone());
            offerWithUserDto.setCity(user.getCity());
            if (user.getCity() != null) {
                String cords = fetchCordsFromApi(user.getCity());
                offerWithUserDto.setCoordinates(cords);
            }
        }
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && !"anonymousUser".equals(authentication.getPrincipal()) && authentication.isAuthenticated()) {
            User currentUser = userDetailsService.loadUser();
            offerWithUserDto.setPermission(offer.getUser().getId().equals(currentUser.getId()));
            offerWithUserDto.setRole(currentUser.getRole());
        }
        offer.setViews(offer.getViews() + 1);
        offerRepository.save(offer);
        return offerWithUserDto;
    }

    private String fetchCordsFromApi(String input) {
        try {
            RestTemplate restTemplate = new RestTemplate();
            String url = "https://places.googleapis.com/v1/places:searchText";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("X-Goog-Api-Key", placesApiKey);
            headers.set("X-Goog-FieldMask", "places.location");

            String requestBody = String.format("{\"textQuery\": \"%s\"}", input);

            HttpEntity<String> entity = new HttpEntity<>(requestBody, headers);
            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.POST, entity, String.class);
            String responseBody = response.getBody();
            JSONObject jsonResponse = new JSONObject(Objects.requireNonNull(responseBody));

            if (!jsonResponse.has("places") || jsonResponse.getJSONArray("places").isEmpty()) return null;
            JSONObject firstPlace = jsonResponse.getJSONArray("places").getJSONObject(0);
            if (!firstPlace.has("location")) return null;

            JSONObject location = firstPlace.getJSONObject("location");
            double latitude = location.getDouble("latitude");
            double longitude = location.getDouble("longitude");
            return latitude + "," + longitude;
        } catch (Exception e) {
            log.error("Error fetching map URL with Places API: {}", e.getMessage());
            return null;
        }
    }

    @Transactional
    @Override
    public Offer createOffer(Offer offer, List<MultipartFile> photos) {
        Objects.requireNonNull(offer, "Offer cannot be null");
        User user = userDetailsService.loadUser();
        if (offerRepository.countByUserId(user.getId()) >= 10)
            throw new InappropriateActionException("Couldn't add, user has added too many offers yet");
        if (isContentToxic(offer.getTitle(), offer.getDescription()))
            throw new InappropriateContentException("Title or description are inappropriate");

        offer.setUser(user);
        Offer savedOffer = offerRepository.save(offer);
        processImages(savedOffer, photos, user.getUsername());

        return savedOffer;
    }

    private boolean isContentToxic(String title, String description) {
        try {
            String apiUrl = "https://language.googleapis.com/v1/documents:moderateText?key=" + cloudNaturalLanguageApiKey;
            String text = title + " " + description;

            JSONObject document = new JSONObject();
            document.put("type", "PLAIN_TEXT");
            document.put("content", text);

            JSONObject payload = new JSONObject();
            payload.put("document", document);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            RestTemplate restTemplate = new RestTemplate();
            HttpEntity<String> request = new HttpEntity<>(payload.toString(), headers);

            ResponseEntity<String> response = restTemplate.postForEntity(apiUrl, request, String.class);
            JSONObject json = new JSONObject(Objects.requireNonNull(response.getBody()));

            JSONArray categories = json.getJSONArray("moderationCategories");

            double maxRisk = 0;

            for (Object obj : categories) {
                JSONObject cat = (JSONObject) obj;
                String name = cat.getString("name");
                double confidence = cat.getDouble("confidence");

                if (name.equals("Toxic") ||
                        name.equals("Insult") ||
                        name.equals("Profanity") ||
                        name.equals("Sexual") ||
                        name.equals("Violence") ||
                        name.equals("Hate")) {

                    maxRisk = Math.max(maxRisk, confidence);
                }
            }
            return maxRisk > 0.55;
        } catch (Exception e) {
            log.error("Natural Language moderation failed: {}", e.getMessage());
            return false;
        }
    }

    private void processImages(Offer offer, List<MultipartFile> photos, String username) {
        offer.clearPhotos();
        if (photos != null && !photos.isEmpty()) {
            if (photos.size() > 8) {
                log.info("Too many images uploaded. Only the first 8 will be used.");
            }
            photos = photos.subList(0, Math.min(photos.size(), 8));

            for (int i = 0; i < photos.size(); i++) {
                MultipartFile file = photos.get(i);
                try {
                    if (file.getSize() > 5 * 1024 * 1024) throw new ImageTooLargeException("Image is too large");
                    if (!isImageValid(file)) throw new MediaNotSupportedException("This is not an acceptable image");
                    String photoUrl = uploadToStorage(file, username, offer.getId(), i + 1);

                    OfferPhoto offerPhoto = new OfferPhoto();
                    offerPhoto.setPhotoUrl(photoUrl);
                    offer.addPhoto(offerPhoto);
                } catch (MediaNotSupportedException e) {
                    log.info("Skipping unsupported image: {}", file.getOriginalFilename());
                } catch (IOException | StorageException e) {
                    log.error("Failed to upload image: {} - Reason: {}", file.getOriginalFilename(), e.getMessage());
                }
            }
        }
        offerRepository.save(offer);
    }

    private boolean isImageValid(MultipartFile file) throws IOException {
        byte[] fileBytes = file.getBytes();
        //PNG
        if (fileBytes[0] == (byte) 0x89 && fileBytes[1] == (byte) 0x50 &&
                fileBytes[2] == (byte) 0x4E && fileBytes[3] == (byte) 0x47 &&
                fileBytes[4] == (byte) 0x0D && fileBytes[5] == (byte) 0x0A &&
                fileBytes[6] == (byte) 0x1A && fileBytes[7] == (byte) 0x0A) {

            return true;
        }
        //JPEG/JPG
        if (fileBytes[0] == (byte) 0xFF && fileBytes[1] == (byte) 0xD8 && fileBytes[2] == (byte) 0xFF) {
            return true;
        }
        //WEBP
        return fileBytes[0] == (byte) 0x52 && fileBytes[1] == (byte) 0x49 &&
                fileBytes[2] == (byte) 0x46 && fileBytes[3] == (byte) 0x46 &&
                fileBytes[4] == (byte) 0x57 && fileBytes[5] == (byte) 0x45 &&
                fileBytes[6] == (byte) 0x42 && fileBytes[7] == (byte) 0x50;
    }

    private String uploadToStorage(MultipartFile file, String username, Long id, int imageIndex) throws StorageException, IOException {
        String filePath = username + "/offer" + id + "/offer" + id + "image" + imageIndex;

        BlobId blobId = BlobId.of(bucketName, filePath);
        BlobInfo blobInfo = BlobInfo.newBuilder(blobId).build();

        storage.create(blobInfo, file.getBytes());

        return filePath;
    }

    @Transactional
    @Override
    public Offer updateOffer(Long id, Offer offer, List<MultipartFile> photos) {
        Objects.requireNonNull(id, "Id cannot be null");
        Objects.requireNonNull(offer, "Offer cannot be null");
        Offer existingOffer = offerRepository.findById(id)
                .orElseThrow(() -> new OfferNotFound("Offer not found"));
        if (!fetchPermission(existingOffer)) {
            throw new NoPermissionException("User has no permission to update offer");
        }
        if (existingOffer.getLastUpdated() != null && existingOffer.getLastUpdated().isAfter(LocalDateTime.now().minusMinutes(5))) {
            throw new AccessDeniedException("User can update offer only once every 5 minutes");
        }
        if (isContentToxic(offer.getTitle(), offer.getDescription())) {
            throw new InappropriateContentException("Title or description are inappropriate");
        }

        Offer updatedOffer = updateContent(existingOffer, offer);
        String username = updatedOffer.getUser().getUsername();
        if (photos == null || photos.size() < existingOffer.getPhotos().size()) {
            deleteImagesFromStorage(username, existingOffer.getId());
        }
        processImages(updatedOffer, photos, username);

        return updatedOffer;
    }

    private Offer updateContent(Offer existingOffer, Offer offer) {
        existingOffer.setTitle(offer.getTitle());
        existingOffer.setBrand(offer.getBrand());
        existingOffer.setModel(offer.getModel());
        existingOffer.setBodyType(offer.getBodyType());
        existingOffer.setYear(offer.getYear());
        existingOffer.setMileage(offer.getMileage());
        existingOffer.setFuel(offer.getFuel());
        existingOffer.setCapacity(offer.getCapacity());
        existingOffer.setPower(offer.getPower());
        existingOffer.setDrive(offer.getDrive());
        existingOffer.setTransmission(offer.getTransmission());
        existingOffer.setColor(offer.getColor());
        existingOffer.setCondition(offer.getCondition());
        existingOffer.setSeats(offer.getSeats());
        existingOffer.setDoors(offer.getDoors());
        existingOffer.setSteeringWheel(offer.getSteeringWheel());
        existingOffer.setCountry(offer.getCountry());
        existingOffer.setVin(offer.getVin());
        existingOffer.setPlate(offer.getPlate());
        existingOffer.setFirstRegistration(offer.getFirstRegistration());
        existingOffer.setDescription(offer.getDescription());
        existingOffer.setPrice(offer.getPrice());
        existingOffer.setCurrency(offer.getCurrency());
        existingOffer.setLastUpdated(LocalDateTime.now());
        offerRepository.save(existingOffer);

        return existingOffer;
    }

    @Transactional
    @Override
    public void deleteOffer(Long id) {
        Objects.requireNonNull(id, "Id cannot be null");
        Offer existingOffer = offerRepository.findById(id)
                .orElseThrow(() -> new OfferNotFound("Offer not found"));
        if (!fetchPermission(existingOffer)) {
            throw new NoPermissionException("User has no permission to delete offer");
        }
        User user = userDetailsService.loadUser();

        List<User> followers = userRepository.findByFollowedOffersContaining(existingOffer);
        followers.forEach(follower -> follower.getFollowedOffers().remove(existingOffer));
        userRepository.saveAll(followers);

        deleteImagesFromStorage(user.getUsername(), existingOffer.getId());

        offerRepository.delete(existingOffer);
    }

    private void deleteImagesFromStorage(String username, Long id) {
        try {
            String folderPrefix = username + "/offer" + id + "/";
            storage.list(bucketName, Storage.BlobListOption.prefix(folderPrefix))
                    .iterateAll()
                    .forEach(Blob::delete);
        } catch (StorageException e) {
            throw new ExternalDeleteException("Failed to delete images for offer with id = " + id + " in Google Cloud: " + e.getMessage());
        }
    }

    @Override
    public boolean fetchPermission(Offer offer) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getPrincipal())) {
            return false;
        }
        User user = userDetailsService.loadUser();
        return offer.getUser().getId().equals(user.getId());
    }

    @Override
    public List<PartialOfferDto> fetchRandomOffers() {
        List<Offer> offers = offerRepository.findRandomOffers();
        return offers.stream()
                .map(this::mapToPartialOfferDto)
                .toList();
    }
}
