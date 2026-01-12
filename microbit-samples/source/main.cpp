#include "MicroBit.h"
#include "crypto.h"
#include <base64.h>

MicroBit uBit;

void onData(MicroBitEvent)
{
    PacketBuffer pb = uBit.radio.datagram.recv();

    char frame[128] = {0};
    memcpy(frame, pb.getBytes(), min(pb.length(), 128));

    // Vérifier encapsulation
    char* start = strchr(frame, '#');
    char* end   = strchr(frame, ':');
    if (!start || !end || end <= start){
        ubit.display.scroll("E");
        return;
    }

    // Extraire Base64
    *end = '\0';
    char* b64 = start + 1;

    // Base64 decode
    uint8_t encrypted[128];
    size_t enc_len = base64_decode(b64, encrypted);

    // Déchiffrement
    uint8_t plaintext[128];
    chacha20_encrypt(encrypted, plaintext, enc_len);

    // Terminaison propre
    plaintext[enc_len] = '\0';

    // Envoi clair sur UART
    uBit.serial.send((char*)plaintext);
    uBit.serial.send("\n");
}


int main()
{
    uBit.init();
    uBit.radio.setGroup(11);
    uBit.radio.enable();
    uBit.serial.setRxBufferSize(248);
    uBit.serial.setTxBufferSize(248);

    uBit.messageBus.listen(MICROBIT_ID_RADIO, MICROBIT_RADIO_EVT_DATAGRAM, onData);
    uBit.display.scroll("init");

    while (true)
    {
        // Lecture série jusqu’à \n
        ManagedString received = uBit.serial.readUntil("\n");
        uBit.serial.send(received);
        //uBit.display.scroll("SERIE REC");
        //uBit.display.scroll(received);

        int len = min(received.length(), 128);
        //uBit.display.scroll(len);

        // Convertir proprement en buffer
        uint8_t raw[128] = {0};
        memcpy(raw, (uint8_t*)received.toCharArray(), len);

        // Chiffrement
        uint8_t encrypted[128];
        chacha20_encrypt(raw, encrypted, len);

        // conversion base64
        char b64[128] = {0};
        int b64_len = 4 * ((len + 2) / 3);
        base64_encode(encrypted, len, b64);
        b64[b64_len] = '\0';

        // encapsulation
        ManagedString frame = ManagedString("#") + ManagedString(b64) + ManagedString(":");

        // --- envoi radio ---
        PacketBuffer packet((uint8_t*)frame.toCharArray(), frame.length());
        uBit.radio.datagram.send(packet);

        //uBit.display.clear();

        uBit.sleep(30);
    }

    release_fiber();
}
