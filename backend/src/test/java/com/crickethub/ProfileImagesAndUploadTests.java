package com.crickethub;

import com.crickethub.entity.Role;
import com.crickethub.entity.User;
import com.crickethub.repository.UserRepository;
import com.crickethub.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ProfileImagesAndUploadTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private JwtService jwtService;

    private User userA;
    private User userB;
    private String tokenA;
    private String tokenB;

    private static final byte[] VALID_PNG = new byte[] {
        (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0x0D
    };

    private static final byte[] VALID_JPEG = new byte[] {
        (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0x10, 'J', 'F', 'I', 'F', 0, 1
    };

    @BeforeEach
    void setUp() {
        long ts = System.nanoTime();
        userA = new User();
        userA.setFullName("Profile User A");
        userA.setUsername("prof_a_" + ts);
        userA.setPhone("+9198" + String.format("%08d", Math.abs(ts % 100000000L)));
        userA.setAccountRole(Role.PLAYER);
        userA.setActive(true);
        userA = userRepository.save(userA);
        tokenA = jwtService.generateToken(userA);

        userB = new User();
        userB.setFullName("Profile User B");
        userB.setUsername("prof_b_" + ts);
        userB.setPhone("+9197" + String.format("%08d", Math.abs((ts + 7) % 100000000L)));
        userB.setAccountRole(Role.PLAYER);
        userB.setActive(true);
        userB = userRepository.save(userB);
        tokenB = jwtService.generateToken(userB);
    }

    @Test
    void avatarAndCoverUploadReplaceRemoveAndAuthorization() throws Exception {
        MockMultipartFile pngAvatar = new MockMultipartFile("file", "avatar.png", "image/png", VALID_PNG);
        MockMultipartFile jpgCover = new MockMultipartFile("file", "cover.jpg", "image/jpeg", VALID_JPEG);
        MockMultipartFile pngCover2 = new MockMultipartFile("file", "cover2.png", "image/png", VALID_PNG);

        // Unauthenticated blocked -> 401
        mockMvc.perform(multipart("/api/users/me/cover-image").file(jpgCover))
            .andExpect(status().isUnauthorized());

        // Upload avatar
        mockMvc.perform(multipart("/api/users/me/profile-picture")
                .file(pngAvatar)
                .header("Authorization", "Bearer " + tokenA))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.profilePictureUrl").isNotEmpty());

        // Upload cover
        String firstCover = mockMvc.perform(multipart("/api/users/me/cover-image")
                .file(jpgCover)
                .header("Authorization", "Bearer " + tokenA))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.profileCoverUrl").isNotEmpty())
            .andReturn().getResponse().getContentAsString();

        // Replace cover
        String secondCover = mockMvc.perform(multipart("/api/users/me/cover-image")
                .file(pngCover2)
                .header("Authorization", "Bearer " + tokenA))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.profileCoverUrl").isNotEmpty())
            .andReturn().getResponse().getContentAsString();

        assertNotEquals(firstCover, secondCover);

        // User B remains untouched
        mockMvc.perform(get("/api/users/me").header("Authorization", "Bearer " + tokenB))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.profileCoverUrl").isEmpty());

        // Remove avatar & cover
        mockMvc.perform(delete("/api/users/me/profile-picture").header("Authorization", "Bearer " + tokenA))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.profilePictureUrl").isEmpty());

        mockMvc.perform(delete("/api/users/me/cover-image").header("Authorization", "Bearer " + tokenA))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.profileCoverUrl").isEmpty());

        User reloadedA = userRepository.findById(userA.getId()).orElseThrow();
        assertNull(reloadedA.getProfilePictureUrl());
        assertNull(reloadedA.getProfileCoverUrl());
        assertEquals(userB.getUsername(), userRepository.findById(userB.getId()).orElseThrow().getUsername());
    }

    @Test
    void invalidImageTypeAndOversizedImageRejected() throws Exception {
        MockMultipartFile svgFile = new MockMultipartFile(
            "file", "bad.svg", "image/svg+xml", "<svg></svg>".getBytes()
        );
        mockMvc.perform(multipart("/api/users/me/cover-image")
                .file(svgFile)
                .header("Authorization", "Bearer " + tokenA))
            .andExpect(status().isBadRequest());

        byte[] oversized = new byte[2 * 1024 * 1024 + 100];
        System.arraycopy(VALID_PNG, 0, oversized, 0, VALID_PNG.length);
        MockMultipartFile tooLarge = new MockMultipartFile("file", "huge.png", "image/png", oversized);
        mockMvc.perform(multipart("/api/users/me/cover-image")
                .file(tooLarge)
                .header("Authorization", "Bearer " + tokenA))
            .andExpect(status().isBadRequest());
    }
}
