# Olusegun Israel Olajire — Engineering & Systems Portfolio

[![GitHub Pages](https://img.shields.io/badge/Live_Portfolio-eazino10.github.io-06b6d4?style=for-the-badge&logo=github)](https://eazino10.github.io)
[![Institution](https://img.shields.io/badge/UNILAG-Computer_Engineering-0f172a?style=for-the-badge)](https://github.com/Eazino10)

Welcome to the source repository for my personal engineering portfolio hosted on **GitHub Pages** at **[eazino10.github.io](https://eazino10.github.io)**. I am a Computer Engineering undergraduate at the **University of Lagos (UNILAG)** specializing in embedded systems, multi-microcontroller telemetry networks, and enterprise security tooling.

---

## Featured Projects

### 1. Dual-MCU Logic Analyzer & Signal Generator
* **Live Showcase:** [`logic analyzer/dual-mcu-logic-analyzer.html`](https://eazino10.github.io/logic%20analyzer/dual-mcu-logic-analyzer.html)
* **Stack:** `C++`, `ESP32-S3`, `ESP32-D0WD-V3`, `1.44" ST7735 TFT`, `0.96" SSD1306 OLED`, `I2C / UART / PWM / SPI`
* **Overview:** Standalone embedded debugging workbench pairing a KY-040 rotary-controlled multi-protocol signal generator with a 4-channel pocket logic analyzer. Captures digital waveforms via single-cycle GPIO register reads (`GPIO.in >> 4`), renders flicker-free 40 MHz SPI graphics via `GFXcanvas16`, and performs real-time 7-bit I2C address sniffing, auto-baud UART ASCII decoding, and PWM frequency/duty-cycle telemetry.

### 2. Automated Power Failover Simulator
* **Live Showcase:** [`failover simulator/automated-power-failover-simulator.html`](https://eazino10.github.io/failover%20simulator/automated-power-failover-simulator.html)
* **Stack:** `C++`, `ESP32-S3`, `ESP32-C3`, `ESP-NOW`, `5V Relays`, `SSD1306 OLED`
* **Overview:** Dual-node IoT telemetry and fault-reporting system modeled on high-availability data center interconnects. Uses connectionless ESP-NOW ping/echo packets to measure round-trip latency (RTT), track packet loss, sample RSSI signal health, and execute automated relay failover upon grid loss detection.

### 3. SOC Syslog Parser & Brute-Force Anomaly Detector
* **Live Showcase:** [`soc detector/soc-syslog-detector.html`](https://eazino10.github.io/soc%20detector/soc-syslog-detector.html)
* **Stack:** `Java`, `Java Swing`, `MySQL`, `JDBC`, `Regex`, `ConcurrentHashMap`
* **Overview:** Multi-threaded security monitoring desktop application that tails live authentication logs and detects SSH brute-force attacks using a 60-second sliding-window algorithm. Generates automated `iptables` firewall drop rules with dual normalized MySQL database and local CSV persistence.

### 4. SCADA-Style Wireless Sensor Network
* **Live Showcase:** [`scada-project.html`](https://eazino10.github.io/scada-project.html)
* **Stack:** `C++`, `ESP-NOW`, `ESP32-S3`, `ESP32-C3`, `Arduino UNO`, `5V Relay Modules`
* **Overview:** Multi-microcontroller wireless telemetry and remote actuation network linking ESP32 sensor nodes with an Arduino UNO relay control node for low-latency industrial monitoring and switching.

---

## Repository Structure

```text
eazino10.github.io/
├── index.html                                           # Main portfolio landing page
├── scada-project.html                                   # SCADA Wireless Sensor Network showcase
├── README.md                                            # Repository documentation
├── logic analyzer/
│   ├── dual-mcu-logic-analyzer.html                     # Logic Analyzer showcase page
│   ├── S3LogicAnalyzer.ino                              # ESP32-S3 4-channel analyzer firmware
│   ├── TargetSignalGenerator.ino                        # ESP32-D0WD-V3 multi-protocol generator firmware
│   ├── DMLA Setup.jpg                                   # Dual-MCU hardware test bench photo
│   ├── 1.44 ST7735 TFT.jpg                              # ST7735 waveform capture photo
│   └── I2C OLED.jpg                                     # SSD1306 target generator UI photo
├── failover simulator/
│   ├── automated-power-failover-simulator.html          # Power Failover Simulator showcase page
│   ├── failover-setup.jpg                               # Hardware breadboard setup photo
│   ├── wiring-diagram.jpeg                              # System interconnect schematic
│   └── firmware/
│       ├── MasterDiagnosticNodeCodeS3.ino               # ESP32-S3 master diagnostic firmware
│       └── TargetTransponderNodeCodeC3.ino              # ESP32-C3 responder node firmware
└── soc detector/
    ├── soc-syslog-detector.html                         # SOC Syslog Detector showcase page
    ├── SocLogAnomalyDetector.java                       # Multi-threaded Java Swing + JDBC engine
    ├── soc_log_monitor.sql                              # Normalized MySQL schema
    ├── mysql-connector-j-9.5.0.jar                      # MySQL JDBC driver
    └── soc syslog P&B detector.png                      # Running SOC dashboard screenshot
```

---

## Contact

* **GitHub:** [@Eazino10](https://github.com/Eazino10)
* **Email:** eazino10@gmail.com