#ifndef CRYPTO_H
#define CRYPTO_H

#include <stdint.h>
#include <stddef.h>

#define CHACHA20_KEY_SIZE 32
#define CHACHA20_BLOCK_SIZE 64
#define CHACHA20_ROUNDS 20

void chacha20_encrypt(uint8_t* input, uint8_t* output, size_t length);

#endif
