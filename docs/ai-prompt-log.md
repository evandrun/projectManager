# AI Prompt Log

**ECE 35400 Phase 3.2 – Project Manager**
Team: Diego Chavez Espinosa, Ethan Van Drunen

| # | Date | Who | Version / FR | Prompt (copy the text) | What the AI produced (brief, not the full code) | What we changed or rejected, and why |
|---|---|---|---|---|---|---|
| 1 | 11/8/2026 | Ethan | v0.1 | Can you tell me how to put my updated code into a pull request in GitHub? | The AI gave me the steps on how to create a pull request through the terminal in IntelliJ. | I had to change what it was telling me to do because the terminal kept showing an error because I was in the wrong project. |
| 2 | 11/14/2026 | Ethan | v0.1 | How do I create a percentage tracker in Java? | The AI gave me a few different sample code options on how to create what I needed in Java. | I rejected a few options because I didn't understand them that well. I read up on how the option I decided on works, so I understood it well. |
| 3 | 11/16/2026 | Diego | v1.0 | Walk me through the steps to set it up as a Spring project? | It walked me through the steps on downloading it and getting it into the existing skeleton. | I've used React + Tailwind for some projects before but was recommended this instead, so all its suggestions were applied. |
| 4 | 11/27/2026 | Ethan | v0.3 | Can you guide me on how to implement the rest of my code into the website that is already in place? | The AI showed me step by step how to update the existing website that Diego made earlier. | Initially I implemented the new code for the website but I received an error (the current website was open). Instead I created a new host for my website to be displayed through. |
| 5 | 12/1/2026 | Diego | v1.0 | Can you explain how to make my login secure? | It suggested using a password hasher with salted SHA-256 and explained how it works. | This information was used and followed to implement NFR-3 and make a secure login. |
| 6 | 12/1/2026 | Diego | v1.0 | Can you walk me through adding NFR-3 to my login? | Helped me develop a PasswordHasher with salted SHA-256 and lockout logic that counts failed attempts. | Claude Code suggested switching to PBKDF2, which is built for passwords and slower to brute-force, and that was implemented. |
| 7 | 12/1/2026 | Diego | v1.0 | What would be the plan to make NFR-5? | Made a plan to make a dated backup copy that restores the same data and runs once a day. | Reviewed the plan, told it to implement it, and made tests for NFR-5, which all passed. |
| 8 | 12/3/2026 | Diego | v1.0 | What suggestions do you have to clean up the repo? | Suggested making version tags and updating the README. | Version tags were applied to help organize the project, and the README was updated with the help of AI. I had to review everything it wrote because it kept making mistakes about how the website worked and used old information. |
