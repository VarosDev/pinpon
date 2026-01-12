#ifndef BASE64_H
#define BASE64_H

#include <stdint.h>
#include <stddef.h>

size_t base64_encode(const uint8_t* input, size_t input_len, char* output);

size_t base64_decode(const char* input, uint8_t* output);

#endif
