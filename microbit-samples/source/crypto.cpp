#include "crypto.h"
#include <string.h>

// Clé et nonce fixes (non sécurisé mais fonctionne)
static uint8_t key[CHACHA20_KEY_SIZE] = {
    0x00, 0x01, 0x02, 0x03, 0x04, 0x05, 0x06, 0x07,
    0x08, 0x09, 0x0a, 0x0b, 0x0c, 0x0d, 0x0e, 0x0f,
    0x10, 0x11, 0x12, 0x13, 0x14, 0x15, 0x16, 0x17,
    0x18, 0x19, 0x1a, 0x1b, 0x1c, 0x1d, 0x1e, 0x1f
};

static uint8_t nonce[8] = { 0,0,0,0,0,0,0,1 };

void chacha20_block(uint32_t state[16], uint8_t *output) {
    uint32_t x[16];
    memcpy(x, state, sizeof(x));

    for (int i = 0; i < CHACHA20_ROUNDS; i += 2) {
        for (int j = 0; j < 16; j += 4) {
            x[j] += x[j + 1]; x[j + 3] ^= x[j]; x[j + 3] = (x[j + 3] << 16) | (x[j + 3] >> 16);
            x[j + 2] += x[j + 3]; x[j] ^= x[j + 2]; x[j] = (x[j] << 12) | (x[j] >> 20);
            x[j + 1] += x[j]; x[j + 3] ^= x[j + 1]; x[j + 3] = (x[j + 3] << 8) | (x[j + 3] >> 24);
            x[j + 2] += x[j + 3]; x[j] ^= x[j + 2]; x[j] = (x[j] << 7) | (x[j] >> 25);
        }
    }

    for (int i = 0; i < 16; i++) {
        uint32_t v = x[i] + state[i];
        output[i * 4]     = (v) & 0xFF;
        output[i * 4 + 1] = (v >> 8) & 0xFF;
        output[i * 4 + 2] = (v >> 16) & 0xFF;
        output[i * 4 + 3] = (v >> 24) & 0xFF;
    }
}

void chacha20_keysetup(uint8_t *key, uint8_t *nonce, uint32_t *state) {
    static const uint8_t sigma[16] = { 0x65, 0x78, 0x70, 0x61, 0x6e, 0x64, 0x20, 0x33, 0x32, 0x2d, 0x62, 0x79, 0x74, 0x65, 0x20, 0x6b };  // ChaCha20 constant

    state[0] = ((uint32_t*)sigma)[0];
    state[1] = ((uint32_t*)sigma)[1];
    state[2] = ((uint32_t*)sigma)[2];
    state[3] = ((uint32_t*)sigma)[3];

    for (int i = 0; i < 8; i++) {
        state[4 + i] = ((uint32_t*)key)[i];
    }

    state[12] = 0;
    state[13] = 0;

    state[14] = ((uint32_t*)nonce)[0];
    state[15] = ((uint32_t*)nonce)[1];
}

void chacha20_encrypt(uint8_t *input, uint8_t *output, size_t length) {
    uint32_t state[16];
    uint8_t block[CHACHA20_BLOCK_SIZE];
    size_t i = 0, j = 0;

    chacha20_keysetup(key, nonce, state);

    while (i < length) {
        chacha20_block(state, block);
        for (j = 0; j < CHACHA20_BLOCK_SIZE && i < length; j++, i++) {
            output[i] = input[i] ^ block[j];
        }
        state[12]++;  // compteur (block counter)
    }
}