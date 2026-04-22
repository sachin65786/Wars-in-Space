# 🚀 Wars in Space – 2D Java Arcade Shooter

A real-time **2D arcade shooter game** built using **Java Swing**, inspired by classic space shooter mechanics. The game delivers smooth rendering, responsive controls, and visually engaging effects for an immersive retro gaming experience.

---

## 🎯 Overview

**Wars in Space** is developed using a custom game loop to ensure consistent frame updates and real-time gameplay. The project demonstrates strong use of **object-oriented design**, **event-driven programming**, and **2D graphics rendering** in Java.

---

## 🎮 Features

* 🎯 **Real-Time Game Loop** for smooth gameplay
* 🎮 **Event-Driven Input Handling** (keyboard controls)
* 💥 **Collision Detection System** for bullets and enemies
* 🧠 **Object-Oriented Architecture** for scalable game components

### ❤️ Gameplay & UI Mechanics

* ❤️ **Dynamic UI System**:

  * Health bar
  * Interactive HUD (Heads-Up Display)

* 🛡️ **Shield System**:

  * Activated using `CTRL + S`
  * Provides protection for **15 seconds**
  * Includes cooldown-based activation logic

* ✨ **Visual Enhancements**:

  * Particle effects for explosions
  * Dynamic background rendering

* 🔊 **Sound Integration**:

  * Shooting effects
  * Explosion sounds
  * Game over audio

* 🏆 **Persistent High Score Tracking** using file storage

* 🧪 **God Mode (Debug Feature)**:

  * Activate using `CTRL + SHIFT + G`
  * Used for testing gameplay up to the final level

---

## 🕹️ Controls

| Key                | Action                       |
| ------------------ | ---------------------------- |
| ⬅️ / ➡️ Arrow Keys | Move Player                  |
| SPACE              | Shoot                        |
| ENTER / R          | Restart Game                 |
| CTRL + S           | Activate Shield (15 seconds) |
| CTRL + SHIFT + G   | Activate God Mode (Testing)  |

---

## 🛠️ Tech Stack

* **Java (Core Java)**
* **Java Swing & AWT**
* **Event Handling & Listeners**
* **File Handling (High Score Storage)**

---

## 📁 Project Structure

```text
Wars-in-Space/
│
├── src/
│   ├── App.java
│   ├── SpaceInvaders.java
│   └── highscore.dat
│
├── assets/
│   ├── alien.png
│   ├── ship.png
│   ├── background.jpg
│   ├── shoot.wav
│   ├── explosion.wav
│   └── gameover.wav
│
├── README.md
└── .gitignore
```

---

## ▶️ How to Run

1. Clone the repository:

```bash
git clone https://github.com/sachin65786/wars-in-space.git
```

2. Navigate to the project:

```bash
cd wars-in-space
```

3. Compile:

```bash
javac -d bin src/*.java
```

4. Run:

```bash
java -cp bin App
```

---

## 🚀 Future Improvements

* Multiple levels & increasing difficulty
* Boss enemies and power-ups
* Enhanced animations and transitions
* Leaderboard system

---

## 👤 Author

**Sachin Barnwal**
GitHub: https://github.com/sachin65786

---

## ⭐ Support

If you found this project interesting, consider giving it a ⭐ on GitHub!
