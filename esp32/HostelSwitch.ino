#include <BluetoothSerial.h>
#include <ESP32Servo.h>

BluetoothSerial SerialBT;

Servo lightServo;
Servo fanServo;

// ==========================================================
// GPIO PINS
// ==========================================================

const int LIGHT_PIN = 13;
const int FAN_PIN   = 12;

// ==========================================================
// SERVO ANGLES
// ==========================================================

const int NEUTRAL = 78;

int LIGHT_UP   = 100;
int LIGHT_DOWN = 50;

int FAN_ON  = 120;
int FAN_OFF = 35;

// ==========================================================
// COMMANDS
// ==========================================================

const String CMD_LIGHT_UP   = "LUP";
const String CMD_LIGHT_DOWN = "LDOWN";
const String CMD_FAN_ON     = "FON";
const String CMD_FAN_OFF    = "FOFF";

// ==========================================================
// CURRENT POSITIONS
// ==========================================================

int lightPos = NEUTRAL;
int fanPos   = NEUTRAL;

// ==========================================================
// HELPER FUNCTIONS
// ==========================================================

void sendResponse(String msg) {
  Serial.println(msg);
  SerialBT.println(msg);
}

void moveServo(Servo &servo, int &currentPos, int targetPos) {

  if (currentPos < targetPos) {

    for (int i = currentPos; i <= targetPos; i++) {
      servo.write(i);
      delay(1);
    }

  } else {

    for (int i = currentPos; i >= targetPos; i--) {
      servo.write(i);
      delay(1);
    }

  }

  currentPos = targetPos;
}

// ==========================================================
// DEVICE ACTIONS
// ==========================================================

void lightUp() {

  moveServo(lightServo, lightPos, LIGHT_UP);
  delay(30);
  moveServo(lightServo, lightPos, NEUTRAL);

  sendResponse("OK : Light UP");
}

void lightDown() {

  moveServo(lightServo, lightPos, LIGHT_DOWN);
  delay(30);
  moveServo(lightServo, lightPos, NEUTRAL);

  sendResponse("OK : Light DOWN");
}

void fanOn() {

  moveServo(fanServo, fanPos, FAN_ON);
  delay(30);
  moveServo(fanServo, fanPos, NEUTRAL);

  sendResponse("OK : Fan ON");
}

void fanOff() {

  moveServo(fanServo, fanPos, FAN_OFF);
  delay(30);
  moveServo(fanServo, fanPos, NEUTRAL);

  sendResponse("OK : Fan OFF");
}

// ==========================================================
// COMMAND ENGINE
// ==========================================================

void executeCommand(String cmd) {

  cmd.trim();
  cmd.toUpperCase();

  if (cmd == CMD_LIGHT_UP) {

    lightUp();

  }
  else if (cmd == CMD_LIGHT_DOWN) {

    lightDown();

  }
  else if (cmd == CMD_FAN_ON) {

    fanOn();

  }
  else if (cmd == CMD_FAN_OFF) {

    fanOff();

  }
  else {

    sendResponse("Unknown Command");

  }

}

// ==========================================================
// BLUETOOTH
// ==========================================================

void setupBluetooth() {

  SerialBT.begin("HostelSwitch");

  Serial.println("Bluetooth Ready");
}

void handleBluetooth() {

  if (!SerialBT.available())
    return;

  String cmd = SerialBT.readStringUntil('\n');

  Serial.print("Bluetooth: ");
  Serial.println(cmd);

  executeCommand(cmd);

}

// ==========================================================
// SERVOS
// ==========================================================

void setupServos() {

  lightServo.attach(LIGHT_PIN);
  fanServo.attach(FAN_PIN);

  lightServo.write(NEUTRAL);
  fanServo.write(NEUTRAL);

  lightPos = NEUTRAL;
  fanPos   = NEUTRAL;

  delay(500);

}

// ==========================================================
// WIFI
// ==========================================================

void setupWiFi() {

  // Empty for now

}

void handleWiFi() {

  // Empty for now

}

// ==========================================================
// SETUP
// ==========================================================

void setup() {

  Serial.begin(115200);

  setupBluetooth();
  setupWiFi();
  setupServos();

  Serial.println("HostelSwitch Ready");

}

// ==========================================================
// LOOP
// ==========================================================

void loop() {

  handleBluetooth();
  handleWiFi();

}