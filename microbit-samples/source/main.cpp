#include "MicroBit.h"

MicroBit uBit;

void onData(MicroBitEvent)
{
    //uBit.display.scroll("RADIO REC");
    PacketBuffer pb = uBit.radio.datagram.recv();
    int len = pb.length();
    uint8_t* data = pb.getBytes();

    //uBit.display.scroll((char*)data);

    char str[64] = {0};
    int copyLen = min(len, 63);
    memcpy(str, data, copyLen);
    str[copyLen] = '\0';

    // Affichage sur l'écran pour debug
    //uBit.display.scroll("SERIE ENV");

    // Envoi vers le port série (terminal Python)
    uBit.serial.send(str);
    uBit.serial.send("\n");   // pour que Python lise ligne par ligne

}

int main()
{
    uBit.init();
    uBit.radio.setGroup(11);
    uBit.radio.enable();

    uBit.messageBus.listen(MICROBIT_ID_RADIO, MICROBIT_RADIO_EVT_DATAGRAM, onData);

    while (true)
    {
        // Lecture série jusqu’à \n
        ManagedString received = uBit.serial.readUntil("\n");
        //uBit.display.scroll("SERIE REC");
        //uBit.display.scroll(received);

        int len = min(received.length(), 63);

        // Convertir proprement en buffer
        uint8_t raw[64] = {0};
        memcpy(raw, (uint8_t*)received.toCharArray(), len);

        // Envoi radio (binaire)
        PacketBuffer packet(raw, len);
        uBit.radio.datagram.send(packet);

        uBit.sleep(30);
    }

    release_fiber();
}
