# Speech Recognition using MFCC and Dynamic Time Warping (DTW)

This project implements a **classical speech recognition system** based on **Mel-Frequency Cepstral Coefficients (MFCC)** and **Dynamic Time Warping (DTW)**.  
The goal of the project is to accurately compare and recognize spoken words that may differ in **speaking speed, duration, and pronunciation**, without using Deep Learning.

---

## 📌 Project Overview

Human speech is inherently variable. The same word can be spoken at different speeds, with different intonations and durations.  
This variability makes direct, frame-by-frame comparison of audio signals unreliable.

To address this problem, the project uses:

- **MFCC** for extracting phonetic features from speech
- **DTW** for aligning and comparing variable-length feature sequences
- **Java** for audio recording, processing, and application logic
- **JavaFX** for a graphical user interface (GUI)

The result is a **template-based speech recognition system** that works well with small datasets and is fully interpretable.

---

## 🧠 Is This Machine Learning or Deep Learning?

- ❌ This project is **not Deep Learning**
- ⚠️ It is **not model-based Machine Learning**
- ✅ It is a **classical, algorithm-based speech recognition approach**

There is:
- no neural network
- no training with backpropagation
- no learned weights

Instead, the system relies on **signal processing and dynamic programming**, which makes it lightweight and explainable.

---

## 🏗 System Architecture

Microphone / WAV File
↓
Audio Preprocessing
↓
Framing & Windowing
↓
FFT & Power Spectrum
↓
Mel Filter Bank
↓
MFCC Extraction
↓
DTW Sequence Matching
↓
Similarity Score

yaml
Copy code

---

## 🎙 Audio Recording (Java)

The project uses Java’s `javax.sound.sampled` API to:

- Access the system microphone
- Record audio in real time
- Save recordings as WAV files
- Ensure consistent format:
    - PCM_SIGNED
    - 16-bit
    - Mono
    - 16 kHz sample rate

This ensures reliable and consistent input for speech processing.

---

## 🎛 Feature Extraction with MFCC

MFCCs are used to represent the **phonetic characteristics of speech**.

The MFCC pipeline includes:
1. Pre-emphasis
2. Framing with overlap
3. Hamming window
4. FFT
5. Power spectrum
6. Mel filter bank
7. Logarithmic scaling
8. Discrete Cosine Transform (DCT)

Each audio frame is represented by **13 MFCC coefficients**, optionally extended with:
- Delta coefficients (first derivative)
- Delta-delta coefficients (second derivative)

---

## ⏱ Sequence Matching with DTW

Dynamic Time Warping (DTW) is used to compare MFCC sequences of different lengths.

DTW:
- Aligns sequences non-linearly along the time axis
- Compensates for differences in speaking speed
- Finds the minimum cumulative distance path

This makes it ideal for **isolated word recognition** with variable durations.

---

## 🖥 Graphical User Interface (JavaFX)

The application includes a JavaFX-based GUI with:

- **Record** button – start audio recording
- **Stop / Save** button – stop recording and save WAV file
- **Analyze** button – extract MFCC features and apply DTW
- Status indicators for user feedback

The GUI demonstrates how **frontend interaction triggers backend audio processing and analysis**.

---

## 📂 Dataset Structure

dataset/
├── hello/
│ ├── sample1.wav
│ ├── sample2.wav
├── yes/
│ ├── sample1.wav
│ ├── sample2.wav

yaml
Copy code

Each folder represents a label (word), and each WAV file is treated as a template.

---

## 📊 Similarity Measurement

- DTW produces a **cumulative distance score**
- Lower distance → higher similarity
- Recognition is performed using:
    - minimum distance selection
    - optional threshold-based decision

---

## ✅ Advantages

- Works with small datasets
- No training phase required
- Fully interpretable and explainable
- Lightweight and resource-efficient
- Strong educational and research value

---

## ⚠️ Limitations

- Computational complexity: **O(N × M)**
- Sensitive to background noise
- Limited generalization compared to Deep Learning models
- Performance depends on MFCC and DTW parameter tuning

---

## 🚀 Possible Improvements

- Noise reduction and normalization
- MFCC parameter optimization
- DTW constraints (e.g., Sakoe–Chiba band)
- Larger and more diverse datasets
- Hybrid approach with Machine Learning or Deep Learning

---

## 🏢 Real-World Applications

- Voice authentication systems
- Call center speech analysis
- Assistive technologies
- Educational speech processing tools
- Research and prototyping environments

---

## 🎓 Conclusion

This project demonstrates how **classical speech recognition techniques** can effectively handle real-world variability in speech.  
By combining MFCC and DTW, the system provides a robust and interpretable solution for comparing spoken words with different durations and speaking speeds.

---

## 👤 Author

**Mammadali Shabanov**  
Khazar University  
Computer Science  