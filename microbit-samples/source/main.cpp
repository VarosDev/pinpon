#include "MicroBit.h"
#include "crypto.h"
#include <base64.h>

MicroBit uBit;

void onData(MicroBitEvent)
{
    PacketBuffer pb = uBit.radio.datagram.recv();

    uint8_t frame[128] = {0};
    int len = min(pb.length(), 128);
    memcpy(frame, pb.getBytes(), len);

    // Vérifier encapsulation
    //char* start = strchr(frame, '#');
    //char* end   = strchr(frame, ':');
    //if (!start || !end || end <= start){
    //    uBit.display.scroll("E");
    //    return;
    //}

    // Extraire Base64
    //*end = '\0';
    //char* b64 = start + 1;

    // Base64 decode
    //uint8_t encrypted[128];
    //size_t enc_len = base64_decode(b64, encrypted);

    // Déchiffrement
    uint8_t plaintext[128];
    chacha20_encrypt(frame, plaintext, len);

    // Terminaison propre
    //plaintext[enc_len] = '\0';

    // Envoi clair sur UART
    //*end = '\0';              // coupe après :
    //char* payload = start + 1;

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
    uBit.serial.send("OK");

    while (true)
    {
        // Lecture série jusqu’à \n
        ManagedString received = uBit.serial.readUntil('\n');
        uBit.serial.send("OK");

        //ManagedString frame = ManagedString("#") + ManagedString(received) + ManagedString(":");
        //uBit.serial.send(received);
        //uBit.serial.send("\n");

        //int len = min(frame.length(), 128);
        int len = min(received.length(), 128);
        //uBit.display.scroll(len);

        // Convertir proprement en buffer
        uint8_t raw[128] = {0};
        memcpy(raw, (uint8_t*)received.toCharArray(), len);

        // Chiffrement
        uint8_t encrypted[128];
        chacha20_encrypt(raw, encrypted, len);

        // conversion base64
        //char b64[128];
        //base64_encode(encrypted, len, b64);

        // encapsulation
        //ManagedString frame = ManagedString("#") + ManagedString(b64) + ManagedString(":");
        //uBit.serial.send(frame);

        // --- DEBUG ---
        //uint8_t debug64[128];
        //base64_decode(b64, debug64);

        //uint8_t debugplain[128];
        //chacha20_encrypt(encrypted, debugplain, len);

        //uBit.serial.send(frame);
        //uBit.serial.send("\n");

        // --- envoi radio ---
        PacketBuffer packet(len);
        memcpy(packet.getBytes(), encrypted, len);
        uBit.radio.datagram.send(packet);

        //uBit.display.clear();

        uBit.sleep(30);
    }
    release_fiber();
}
