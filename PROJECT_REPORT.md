# Project Report
## Blockchain-Based Supply Chain Simulator Using Core Java

### Academic Information
- Student Name: ____________________
- Roll Number: ____________________
- Program: B.Tech CSE (2nd Semester)
- Course: Object-Oriented Programming / Data Structures
- Institute: ____________________
- Submission Date: ____________________

---

## 1. Abstract
This project presents a blockchain-based supply chain simulator developed fully in Core Java without using external blockchain libraries. The system records supply chain events as cryptographically linked blocks to ensure transparency, traceability, and tamper-evidence. Each block stores a transaction event such as manufacturing, transit, warehouse updates, and final delivery. SHA-256 hashing is used to generate unique fingerprints for each block, and Proof of Work is applied through nonce-based mining to enforce computational integrity.

The implementation demonstrates key computer science concepts including Object-Oriented Programming, data structures, immutability, encapsulation, and basic cryptography. A red-and-white Java Swing GUI was developed to make interaction user-friendly. The final system supports product registration, status/location updates, product history tracing, full ledger visualization, and blockchain integrity verification.

---

## 2. Introduction
Supply chain systems involve multiple stakeholders such as manufacturers, transporters, warehouses, retailers, and customers. In traditional systems, records are often maintained in separate databases or spreadsheets. This creates issues such as inconsistent records, difficulty in auditing, and risk of data manipulation.

Blockchain technology provides a strong alternative by maintaining an append-only ledger where each new record depends on all previous records through cryptographic linkage. This project adapts blockchain fundamentals into a practical simulator for supply chain tracking.

---

## 3. Problem Statement
Traditional supply chain tracking suffers from the following problems:
1. Lack of a single trusted and shared record.
2. Records can be modified without detection.
3. Product history is difficult to audit end-to-end.
4. Counterfeit and fraud risks increase when traceability is weak.
5. Multi-party trust requires expensive reconciliation.

---

## 4. Proposed Solution
The proposed solution is a blockchain-inspired ledger where:
1. Every supply chain event is represented as an immutable transaction.
2. Each transaction is stored in a block.
3. Every block stores the previous block hash to create an unbroken chain.
4. SHA-256 hash is used to detect any modification.
5. Proof of Work mining ensures each block must satisfy a difficulty target.
6. A GUI provides operations for registration, updates, tracing, and verification.

---

## 5. Objectives
1. Build blockchain mechanics from scratch in Java.
2. Demonstrate OOP principles through modular design.
3. Implement SHA-256 hashing using java.security.MessageDigest.
4. Store blockchain in an ArrayList-based chain manager.
5. Verify integrity through hash recalculation and linkage checks.
6. Simulate supply chain lifecycle from origin to delivery.
7. Provide an easy-to-use GUI for interaction.

---

## 6. Scope of the Project
### In Scope
- Single-node blockchain simulation.
- Product lifecycle event tracking.
- Chain integrity checks.
- Educational tampering demonstration.
- GUI-based interaction.

### Out of Scope
- Distributed peer-to-peer network.
- Consensus protocols across multiple nodes.
- Smart contracts.
- Real-time cloud database integration.
- Production-level authentication and authorization.

---

## 7. Technology Stack
- Language: Java 21
- Core Libraries: java.security, java.time, java.util
- GUI Framework: Java Swing
- Build Method: javac command-line compilation
- Execution: java runtime command

---

## 8. System Design and Architecture
The project is divided into clean modules:

1. Crypto Utility Layer
   - Handles SHA-256 hash generation.
   - Responsibility isolated in one utility class.

2. Domain Layer
   - ProductStatus enum defines legal lifecycle states.
   - Transaction class models immutable event data.

3. Block Layer
   - Block class stores index, timestamp, transaction, previous hash, nonce, and current hash.
   - Includes hash calculation and mining support.

4. Chain Management Layer
   - Blockchain class owns the ArrayList of blocks.
   - Creates genesis block, adds mined blocks, validates chain, supports product-based queries.

5. Interface Layer
   - Swing GUI for user interaction.
   - Features: dashboard, product registration, updates, ledger view, trace, verify, tamper demo.

---

## 9. Data Structures and Algorithms
### 9.1 Data Structure Choice
ArrayList is used to store blocks because:
1. New blocks are always appended to the end.
2. Index-based access is efficient for validation checks.
3. The blockchain is append-only in nature.

### 9.2 Hashing Algorithm
SHA-256 is used to convert block data into a fixed-length 64-character hexadecimal hash.

### 9.3 Mining Algorithm (Proof of Work)
Mining increments nonce until block hash starts with required leading zeros.
Difficulty level controls computational effort.

### 9.4 Chain Validation Algorithm
For each block except genesis:
1. Recalculate hash and compare with stored hash.
2. Verify previousHash equals prior block hash.
If either check fails, chain is invalid.

---

## 10. OOP Concepts Demonstrated
1. Encapsulation
   - Fields are private and accessed through getters.

2. Immutability
   - Transaction class is immutable and final.

3. Single Responsibility Principle
   - Crypto, block logic, chain logic, and UI are separated.

4. Utility Class Pattern
   - Hashing utility is static and non-instantiable.

5. Type Safety
   - Enum prevents invalid status values.

6. Dependency Injection and Composition Root
   - Main class wires Blockchain and GUI dependencies.

---

## 11. Functional Features Implemented
1. Product Registration
   - Creates first blockchain event with initial status.

2. Product Status/Location Update
   - Appends new transaction block for existing product.

3. Full Ledger View
   - Displays all blocks in sequence.

4. Product Traceability
   - Filters chain by Product ID to show complete journey.

5. Chain Integrity Verification
   - Validates cryptographic consistency of entire chain.

6. Tampering Demonstration
   - Shows how integrity check detects manipulated data.

---

## 12. GUI Overview
The Swing GUI follows a red-and-white clean design and includes:
1. Header with chain status badge.
2. Sidebar navigation for core modules.
3. Card-based content panels.
4. Styled tables/forms for readability.
5. System log panel for mining and validation output.

GUI keeps responsiveness by using background workers for expensive operations like mining.

---

## 13. Testing and Validation
### 13.1 Test Cases
1. Add product to empty chain after genesis.
2. Update product multiple times and verify sequence.
3. Validate untampered chain returns true.
4. Simulate tampering and ensure validation fails.
5. Trace unknown Product ID and verify graceful handling.

### 13.2 Observed Results
- Blocks are mined successfully with difficulty target.
- Hash linkage remains consistent for normal operations.
- Any forced modification breaks integrity check.
- Product history retrieval works in chronological order.

---

## 14. Results and Discussion
The project successfully demonstrates core blockchain behavior in a supply chain context. The design provides clear visibility into product movement and ownership/status transitions. Most importantly, data tampering becomes detectable through cryptographic linkage.

As an educational system, it effectively connects theory and implementation across OOP, data structures, and cryptography. The GUI further improves usability and project presentation quality.

---

## 15. Limitations
1. Single-node simulation only.
2. Data currently in-memory unless extended with persistence.
3. No distributed consensus mechanism.
4. No digital signature verification for actor identity.
5. Not optimized for very large-scale datasets.

---

## 16. Future Enhancements
1. Multi-node peer-to-peer synchronization.
2. Persistent storage (file or database).
3. Public/private key signatures for transaction authenticity.
4. Role-based user management.
5. REST API layer for web/mobile integration.
6. Analytics dashboards for supply chain KPIs.

---

## 17. Conclusion
This project proves that blockchain fundamentals can be implemented from scratch using core Java. By combining SHA-256 hashing, block linking, and Proof of Work, the system ensures tamper-evident record keeping for supply chain events. The modular architecture and GUI make the solution educational, practical, and extensible for future enhancements.

---

## 18. How to Compile and Run
From project root:

1. Compile:
   - & "C:\Users\ahmad\.jdks\ms-21.0.9\bin\javac.exe" -d out -sourcepath src src/com/supplychain/Main.java

2. Run:
   - & "C:\Users\ahmad\.jdks\ms-21.0.9\bin\java.exe" -cp out com.supplychain.Main

---

## 19. References
1. Oracle Java Documentation: java.security.MessageDigest
2. Oracle Java Swing Tutorial
3. Satoshi Nakamoto, Bitcoin: A Peer-to-Peer Electronic Cash System, 2008
4. NIST FIPS 180-4 (Secure Hash Standard)
5. Standard OOP and Data Structures course materials
