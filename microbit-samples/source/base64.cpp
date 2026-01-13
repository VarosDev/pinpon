#include "base64.h"
#include <string.h>

static const char b64_table[] =
    "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/=";

size_t base64_encode(const uint8_t* input, size_t input_len, char* output)
{
    size_t i = 0, j = 0;

    while (i < input_len) {
        uint32_t octet_a = i < input_len ? input[i++] : 0;
        uint32_t octet_b = i < input_len ? input[i++] : 0;
        uint32_t octet_c = i < input_len ? input[i++] : 0;

        uint32_t triple = (octet_a << 16) | (octet_b << 8) | octet_c;

        output[j++] = b64_table[(triple >> 18) & 0x3F];
        output[j++] = b64_table[(triple >> 12) & 0x3F];
        output[j++] = (i - 1 > input_len) ? '=' : b64_table[(triple >> 6) & 0x3F];
        output[j++] = (i > input_len)     ? '=' : b64_table[triple & 0x3F];
    }

    output[j] = '\0';
    return j;
}

static int b64_index(char c) {
    if ('A' <= c && c <= 'Z') return c - 'A';
    if ('a' <= c && c <= 'z') return c - 'a' + 26;
    if ('0' <= c && c <= '9') return c - '0' + 52;
    if (c == '+') return 62;
    if (c == '/') return 63;
    return -1;
}

size_t base64_decode(const char* input, uint8_t* output)
{
    size_t len = strlen(input);
    size_t i = 0, j = 0;
    uint32_t buf = 0;
    int bits = 0;

    while (i < len) {
        if (input[i] == '=') break;

        int val = b64_index(input[i++]);
        if (val < 0) continue;

        buf = (buf << 6) | val;
        bits += 6;

        if (bits >= 8) {
            bits -= 8;
            output[j++] = (buf >> bits) & 0xFF;
        }
    }

    return j;
}
