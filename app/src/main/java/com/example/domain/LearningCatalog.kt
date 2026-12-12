package com.example.domain

data class QuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class LessonContent(
    val id: String,
    val title: String,
    val summary: String,
    val explanation: String,
    val codeExample: String,
    val codeLanguage: String,
    val practiceExercise: String,
    val practiceHint: String
)

data class CourseDefinition(
    val id: String,
    val title: String,
    val subtitle: String,
    val difficulty: String,
    val estimatedMinutes: Int,
    val lessons: List<LessonContent>,
    val quiz: List<QuizQuestion>
)

data class DailyChallenge(
    val id: String,
    val title: String,
    val prompt: String,
    val language: String,
    val starterCode: String,
    val expectedSubstring: String,
    val hint: String
)

object LearningCatalog {
    val dailyChallenges = listOf(
        DailyChallenge(
            id = "dc_1",
            title = "Reverse Words in a String",
            prompt = "Write a Kotlin function `reverseWords(s: String)` that reverses the order of words without extra spaces.",
            language = "Kotlin",
            starterCode = "fun reverseWords(s: String): String {\n    // Split by spaces and reverse\n    return s.trim().split(Regex(\"\\\\s+\")).reversed().joinToString(\" \")\n}",
            expectedSubstring = "reversed()",
            hint = "Use trim(), split(Regex(\"\\\\s+\")), reversed(), and joinToString(\" \")."
        ),
        DailyChallenge(
            id = "dc_2",
            title = "Valid Anagram Check",
            prompt = "Complete the Python function to check if two strings have the exact same character counts.",
            language = "Python",
            starterCode = "def is_anagram(a: str, b: str) -> bool:\n    return sorted(a) == sorted(b)",
            expectedSubstring = "sorted",
            hint = "Sorting both strings and comparing them checks character frequency in O(n log n)."
        )
    )

    val courses: List<CourseDefinition> = listOf(
        course(
            id = "html",
            title = "HTML",
            subtitle = "Structure web pages with semantic tags",
            difficulty = "Beginner",
            minutes = 35,
            lang = "HTML",
            lessons = listOf(
                LessonContent(
                    id = "html_1",
                    title = "Document Structure & Headings",
                    summary = "Learn how every HTML page starts and how headings organize content.",
                    explanation = "HTML stands for HyperText Markup Language. Every HTML5 document starts with <!DOCTYPE html>, wraps everything inside <html>, puts metadata in <head>, and puts visible page content inside <body>.",
                    codeExample = "<!DOCTYPE html>\n<html lang=\"en\">\n<head>\n  <meta charset=\"UTF-8\">\n  <title>My First Page</title>\n</head>\n<body>\n  <h1>Welcome to DevPocket</h1>\n  <p>HTML gives your web page clear structure.</p>\n</body>\n</html>",
                    codeLanguage = "HTML",
                    practiceExercise = "Add a <h2> subheading and a second <p> paragraph inside <body>.",
                    practiceHint = "Use <h2>About Me</h2> right below the first paragraph."
                ),
                LessonContent(
                    id = "html_2",
                    title = "Links, Images & Lists",
                    summary = "Connect pages with <a>, show images with <img>, and group items.",
                    explanation = "Links use the <a href=\"...\"> tag. Images use <img src=\"...\" alt=\"...\"> with descriptive alt text for accessibility. Ordered lists use <ol> and bulleted lists use <ul>.",
                    codeExample = "<nav>\n  <ul>\n    <li><a href=\"https://developer.mozilla.org\">MDN Docs</a></li>\n    <li><a href=\"#projects\">Projects</a></li>\n  </ul>\n</nav>\n<img src=\"avatar.png\" alt=\"Developer profile avatar\" width=\"120\">",
                    codeLanguage = "HTML",
                    practiceExercise = "Create an ordered list <ol> with your top 3 programming goals.",
                    practiceHint = "Wrap each item in <li>...</li> inside <ol>...</ol>."
                ),
                LessonContent(
                    id = "html_3",
                    title = "Forms & Semantic Elements",
                    summary = "Collect user input cleanly with <form>, <label>, and <input>.",
                    explanation = "Semantic tags like <header>, <main>, <article>, and <footer> explain what content means to browsers and screen readers. Always pair <label for=\"id\"> with each <input>.",
                    codeExample = "<main>\n  <form action=\"/subscribe\" method=\"post\">\n    <label for=\"email\">Email</label>\n    <input id=\"email\" type=\"email\" required placeholder=\"you@dev.io\">\n    <button type=\"submit\">Join</button>\n  </form>\n</main>",
                    codeLanguage = "HTML",
                    practiceExercise = "Add a password <input type=\"password\"> field with a matching <label>.",
                    practiceHint = "Match the label's 'for' attribute with the input's 'id'."
                )
            ),
            quiz = listOf(
                QuizQuestion("Which tag defines the largest main heading?", listOf("<h6>", "<head>", "<h1>", "<title>"), 2, "<h1> is the top-level heading in HTML."),
                QuizQuestion("Which attribute provides alternative text for an image?", listOf("title", "alt", "src", "href"), 1, "The alt attribute describes the image for screen readers and broken links."),
                QuizQuestion("Which tag creates a clickable hyperlink?", listOf("<link>", "<a>", "<nav>", "<url>"), 1, "The anchor tag <a> with href creates hyperlinks.")
            )
        ),
        course(
            id = "css",
            title = "CSS",
            subtitle = "Style layouts, colors, Flexbox, and Grid",
            difficulty = "Beginner",
            minutes = 40,
            lang = "CSS",
            lessons = listOf(
                LessonContent(
                    id = "css_1",
                    title = "Selectors & Box Model",
                    summary = "Understand content, padding, border, and margin.",
                    explanation = "Every HTML element is a rectangular box. Padding adds space inside the border, while margin adds space outside the border. Setting box-sizing: border-box makes width calculations predictable.",
                    codeExample = "* {\n  box-sizing: border-box;\n}\n.card {\n  background: #0f172a;\n  color: #e2e8f0;\n  padding: 16px;\n  border: 1px solid #1e293b;\n  border-radius: 12px;\n  margin: 12px 0;\n}",
                    codeLanguage = "CSS",
                    practiceExercise = "Add a cyan accent border on hover using .card:hover.",
                    practiceHint = "Use `.card:hover { border-color: #06b6d4; }`."
                ),
                LessonContent(
                    id = "css_2",
                    title = "Flexbox & Responsive Grid",
                    summary = "Align items effortlessly in rows, columns, and responsive grids.",
                    explanation = "Flexbox (display: flex) is ideal for 1-dimensional rows or columns. CSS Grid (display: grid) handles 2-dimensional layouts cleanly with gap spacing.",
                    codeExample = ".toolbar {\n  display: flex;\n  justify-content: space-between;\n  align-items: center;\n  gap: 12px;\n}\n.grid {\n  display: grid;\n  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));\n  gap: 16px;\n}",
                    codeLanguage = "CSS",
                    practiceExercise = "Center a single button horizontally and vertically inside a 100vh container.",
                    practiceHint = "Combine `display: flex; justify-content: center; align-items: center; min-height: 100vh;`."
                )
            ),
            quiz = listOf(
                QuizQuestion("Which property adds space inside an element's border?", listOf("margin", "padding", "gap", "outline"), 1, "Padding is inner spacing between content and border."),
                QuizQuestion("Which CSS value enables Flexbox?", listOf("display: grid", "position: flex", "display: flex", "float: left"), 2, "`display: flex` activates Flexbox on a container."),
                QuizQuestion("What does `box-sizing: border-box` include in width?", listOf("Only content", "Content + padding + border", "Margin only", "Shadow"), 1, "border-box includes padding and border inside the declared width.")
            )
        ),
        course(
            id = "javascript",
            title = "JavaScript",
            subtitle = "Variables, functions, DOM, and async/await",
            difficulty = "Beginner",
            minutes = 50,
            lang = "JavaScript",
            lessons = listOf(
                LessonContent(
                    id = "js_1",
                    title = "Variables, Arrays & Functions",
                    summary = "Use const, let, arrow functions, and array methods.",
                    explanation = "Use `const` by default and `let` only when a variable needs reassignment. Modern JavaScript relies heavily on arrow functions and array helpers like `.map()` and `.filter()`.",
                    codeExample = "const scores = [72, 95, 88, 61];\nconst passing = scores.filter(s => s >= 70);\nconst doubled = passing.map(s => s * 1.1);\nconsole.log('Passing:', passing);\nconsole.log('Boosted:', doubled);",
                    codeLanguage = "JavaScript",
                    practiceExercise = "Filter an array of strings to keep only words longer than 4 characters.",
                    practiceHint = "Use `words.filter(w => w.length > 4)`."
                ),
                LessonContent(
                    id = "js_2",
                    title = "Promises & Async / Await",
                    summary = "Fetch API data cleanly without callback hell.",
                    explanation = "Async functions always return a Promise. Inside an `async` function, `await` pauses until the Promise resolves, and `try/catch` handles network errors cleanly.",
                    codeExample = "async function loadUser(username) {\n  try {\n    const res = await fetch(`https://api.github.com/users/\${username}`);\n    if (!res.ok) throw new Error('HTTP ' + res.status);\n    const data = await res.json();\n    console.log(data.login, data.public_repos);\n  } catch (err) {\n    console.error('Failed:', err.message);\n  }\n}\nloadUser('octocat');",
                    codeLanguage = "JavaScript",
                    practiceExercise = "Write an async helper that awaits two promises in parallel with `Promise.all`.",
                    practiceHint = "Use `const [a, b] = await Promise.all([p1, p2]);`."
                )
            ),
            quiz = listOf(
                QuizQuestion("Which keyword prevents reassigning a variable binding?", listOf("var", "let", "const", "static"), 2, "`const` creates a read-only binding reference."),
                QuizQuestion("What does an `async` function always return?", listOf("Undefined", "A Promise", "An Array", "A Boolean"), 1, "Every `async` function wraps its return value in a Promise."),
                QuizQuestion("Which method transforms each element of an array into a new array?", listOf("forEach", "map", "push", "reduce"), 1, "`.map()` returns a new transformed array of the same length.")
            )
        ),
        course(
            id = "python",
            title = "Python",
            subtitle = "Clean syntax, lists, dicts, and functions",
            difficulty = "Beginner",
            minutes = 45,
            lang = "Python",
            lessons = listOf(
                LessonContent(
                    id = "py_1",
                    title = "Data Structures & Comprehensions",
                    summary = "Master lists, dictionaries, and concise list comprehensions.",
                    explanation = "Python uses indentation instead of braces. Lists store ordered items, and dictionaries store fast key-value pairs. List comprehensions build new lists in one readable line.",
                    codeExample = "languages = ['Kotlin', 'Python', 'Rust', 'Go']\nshort_names = [lang.upper() for lang in languages if len(lang) <= 4]\n\nprofile = {'name': 'Anil', 'level': 'Builder'}\nprint(short_names)\nprint(profile.get('name'))",
                    codeLanguage = "Python",
                    practiceExercise = "Create a dictionary mapping numbers 1..5 to their squares.",
                    practiceHint = "Use `{n: n * n for n in range(1, 6)}`."
                ),
                LessonContent(
                    id = "py_2",
                    title = "Functions, Classes & Error Handling",
                    summary = "Write reusable functions with type hints and safe try/except blocks.",
                    explanation = "Type hints (`def greet(name: str) -> str:`) make code easier to understand and test. Always catch specific exceptions instead of bare `except:`.",
                    codeExample = "def divide(a: float, b: float) -> float:\n    if b == 0:\n        raise ValueError('Cannot divide by zero')\n    return a / b\n\ntry:\n    print(divide(10, 2))\nexcept ValueError as err:\n    print('Error:', err)",
                    codeLanguage = "Python",
                    practiceExercise = "Write a `Book` class with `title` and `pages` attributes and a `summary()` method.",
                    practiceHint = "Define `__init__(self, title: str, pages: int)`."
                )
            ),
            quiz = listOf(
                QuizQuestion("How does Python define code blocks?", listOf("Curly braces {}", "Indentation", "BEGIN/END", "Parentheses"), 1, "Python relies on consistent indentation."),
                QuizQuestion("Which method safely reads a dictionary key with a default fallback?", listOf("dict.read()", "dict.find()", "dict.get()", "dict.fetch()"), 2, "`dict.get(key, default)` avoids KeyError."),
                QuizQuestion("Which keyword handles exceptions in Python?", listOf("catch", "rescue", "except", "handle"), 2, "Python uses `try` and `except`.")
            )
        ),
        course(
            id = "java",
            title = "Java",
            subtitle = "OOP, collections, streams, and records",
            difficulty = "Beginner",
            minutes = 50,
            lang = "Java",
            lessons = listOf(
                LessonContent(
                    id = "java_1",
                    title = "Classes, Records & Interfaces",
                    summary = "Model domain objects cleanly with modern Java.",
                    explanation = "Java is statically typed and object-oriented. Modern Java (16+) adds `record` types to remove boilerplate getters, `equals`, and `toString` for immutable data.",
                    codeExample = "import java.util.List;\n\npublic class Main {\n    record Tool(String name, String category) {}\n\n    public static void main(String[] args) {\n        var tools = List.of(\n            new Tool(\"JSON Formatter\", \"Code\"),\n            new Tool(\"DNS Lookup\", \"Network\")\n        );\n        tools.forEach(t -> System.out.println(t.name()));\n    }\n}",
                    codeLanguage = "Java",
                    practiceExercise = "Add a filter in a Java Stream to print only tools in the 'Code' category.",
                    practiceHint = "Use `tools.stream().filter(t -> t.category().equals(\"Code\"))...`."
                )
            ),
            quiz = listOf(
                QuizQuestion("What does the `record` keyword generate automatically?", listOf("Only a constructor", "Constructor, accessors, equals, hashCode, toString", "Mutable setters", "SQL tables"), 1, "Java records create immutable data carriers automatically."),
                QuizQuestion("Which entry point method starts a Java program?", listOf("start()", "run()", "public static void main(String[] args)", "init()"), 2, "The JVM looks for `public static void main(String[] args)`.")
            )
        ),
        course(
            id = "kotlin",
            title = "Kotlin",
            subtitle = "Null safety, data classes, and Coroutines",
            difficulty = "Beginner",
            minutes = 55,
            lang = "Kotlin",
            lessons = listOf(
                LessonContent(
                    id = "kotlin_1",
                    title = "Null Safety & Data Classes",
                    summary = "Eliminate NullPointerExceptions at compile time.",
                    explanation = "In Kotlin, types are non-null by default. Add `?` (`String?`) when null is allowed, use `?.` for safe calls, and `?:` (Elvis operator) for defaults. `val` is read-only; `var` is mutable.",
                    codeExample = "data class Developer(val name: String, val bio: String? = null)\n\nfun main() {\n    val dev = Developer(\"Maya\")\n    val bioLength = dev.bio?.length ?: 0\n    println(\"\${dev.name} bio length: \$bioLength\")\n}",
                    codeLanguage = "Kotlin",
                    practiceExercise = "Write a function that safely uppercases a nullable `String?` or returns \"GUEST\".",
                    practiceHint = "Use `name?.uppercase() ?: \"GUEST\"`."
                ),
                LessonContent(
                    id = "kotlin_2",
                    title = "Coroutines & Flow",
                    summary = "Run background work without blocking the Android main thread.",
                    explanation = "Coroutines are lightweight suspendable computations. `suspend` functions pause without blocking threads, and `Flow` emits streams of asynchronous values over time.",
                    codeExample = "import kotlinx.coroutines.*\n\nsuspend fun fetchGreeting(): String {\n    delay(300)\n    return \"Hello from Coroutine!\"\n}\n\nfun main() = runBlocking {\n    println(fetchGreeting())\n}",
                    codeLanguage = "Kotlin",
                    practiceExercise = "Launch two `async` coroutines and `await()` both results together.",
                    practiceHint = "Use `val a = async { ... }; val b = async { ... }; println(a.await() + b.await())`."
                )
            ),
            quiz = listOf(
                QuizQuestion("What does `?:` (the Elvis operator) do in Kotlin?", listOf("Throws an exception", "Provides a fallback value when the left side is null", "Declares a nullable type", "Creates a loop"), 1, "The Elvis operator returns the right-hand expression if the left-hand side is null."),
                QuizQuestion("Which keyword creates an immutable variable reference?", listOf("var", "let", "val", "const"), 2, "`val` declares a read-only reference.")
            )
        ),
        course(
            id = "c",
            title = "C",
            subtitle = "Pointers, memory, structs, and arrays",
            difficulty = "Intermediate",
            minutes = 55,
            lang = "C",
            lessons = listOf(
                LessonContent(
                    id = "c_1",
                    title = "Pointers & Memory Basics",
                    summary = "Understand addresses (&) and dereferencing (*).",
                    explanation = "C gives you direct control over memory. `&x` gets the memory address of `x`, while `*ptr` reads or modifies the value stored at that address.",
                    codeExample = "#include <stdio.h>\n\nint main(void) {\n    int score = 42;\n    int *ptr = &score;\n    *ptr = 99;\n    printf(\"score = %d\\n\", score);\n    return 0;\n}",
                    codeLanguage = "C",
                    practiceExercise = "Write a `swap(int *a, int *b)` function using pointers.",
                    practiceHint = "Use a temporary `int tmp = *a; *a = *b; *b = tmp;`."
                )
            ),
            quiz = listOf(
                QuizQuestion("Which operator gets the memory address of a variable in C?", listOf("*", "&", "->", "%"), 1, "The `&` operator returns the address of a variable."),
                QuizQuestion("Which function allocates dynamic heap memory in C?", listOf("new()", "alloc()", "malloc()", "heap()"), 2, "`malloc(size)` allocates bytes on the heap (always pair with `free`).")
            )
        ),
        course(
            id = "cpp",
            title = "C++",
            subtitle = "STL containers, RAII, and smart pointers",
            difficulty = "Intermediate",
            minutes = 55,
            lang = "C++",
            lessons = listOf(
                LessonContent(
                    id = "cpp_1",
                    title = "Vectors, References & Smart Pointers",
                    summary = "Write safe modern C++ without manual `delete`.",
                    explanation = "Modern C++ uses `std::vector` for dynamic arrays and `std::unique_ptr` for automatic memory management (RAII), preventing memory leaks.",
                    codeExample = "#include <iostream>\n#include <vector>\n#include <memory>\n\nint main() {\n    std::vector<int> nums = {10, 20, 30};\n    auto ptr = std::make_unique<int>(42);\n    for (int n : nums) std::cout << n << \" \";\n    std::cout << \"\\nSmart ptr: \" << *ptr << std::endl;\n    return 0;\n}",
                    codeLanguage = "C++",
                    practiceExercise = "Use `std::sort` from `<algorithm>` to sort a vector in descending order.",
                    practiceHint = "Pass `nums.rbegin(), nums.rend()` or a comparator."
                )
            ),
            quiz = listOf(
                QuizQuestion("Which smart pointer represents exclusive ownership in C++?", listOf("std::shared_ptr", "std::unique_ptr", "std::weak_ptr", "raw pointer"), 1, "`std::unique_ptr` owns a resource exclusively and frees it automatically.")
            )
        ),
        course(
            id = "sql",
            title = "SQL",
            subtitle = "Queries, joins, grouping, and indexes",
            difficulty = "Beginner",
            minutes = 45,
            lang = "SQL",
            lessons = listOf(
                LessonContent(
                    id = "sql_1",
                    title = "SELECT, WHERE & Aggregations",
                    summary = "Query, filter, and summarize relational tables.",
                    explanation = "SQL queries databases cleanly. You can test this exact SQL code directly in DevPocket's Code Editor using the Run button!",
                    codeExample = "CREATE TABLE tools (id INTEGER PRIMARY KEY, name TEXT, category TEXT, uses INTEGER);\nINSERT INTO tools VALUES (1, 'JSON Formatter', 'Code', 120);\nINSERT INTO tools VALUES (2, 'DNS Lookup', 'Network', 85);\nINSERT INTO tools VALUES (3, 'JWT Decoder', 'Utility', 95);\n\nSELECT category, COUNT(*) AS total, SUM(uses) AS total_uses\nFROM tools\nGROUP BY category\nORDER BY total_uses DESC;",
                    codeLanguage = "SQL",
                    practiceExercise = "Open this example in the Code Editor and add a WHERE clause for `uses > 90`.",
                    practiceHint = "Place `WHERE uses > 90` before `GROUP BY`."
                )
            ),
            quiz = listOf(
                QuizQuestion("Which clause filters rows before grouping?", listOf("HAVING", "WHERE", "ORDER BY", "LIMIT"), 1, "`WHERE` filters rows before `GROUP BY`; `HAVING` filters groups after.")
            )
        ),
        course(
            id = "git",
            title = "Git and GitHub",
            subtitle = "Branches, commits, merges, and pull requests",
            difficulty = "Beginner",
            minutes = 35,
            lang = "Markdown",
            lessons = listOf(
                LessonContent(
                    id = "git_1",
                    title = "Staging, Committing & Branching",
                    summary = "Track every change safely and collaborate using branches.",
                    explanation = "Git saves snapshots called commits. Always work on a feature branch instead of directly on `main`, stage changes with `git add`, and write clear commit messages.",
                    codeExample = "# Create a feature branch\ngit switch -c feature/login-screen\n\n# Stage and commit\ngit add .\ngit commit -m \"Add Google Sign-In button\"\n\n# Push branch to GitHub\ngit push -u origin feature/login-screen",
                    codeLanguage = "Markdown",
                    practiceExercise = "Check your recent commit history with `git log --oneline -n 5`.",
                    practiceHint = "Use the Git Command Helper in DevPocket Tools to explore more commands."
                )
            ),
            quiz = listOf(
                QuizQuestion("Which command stages modified files for the next commit?", listOf("git commit", "git add", "git push", "git branch"), 1, "`git add` moves changes into the staging area.")
            )
        ),
        course(
            id = "react",
            title = "React",
            subtitle = "Components, props, useState, and useEffect",
            difficulty = "Intermediate",
            minutes = 45,
            lang = "JavaScript",
            lessons = listOf(
                LessonContent(
                    id = "react_1",
                    title = "Components, Props & Hooks",
                    summary = "Build declarative UIs that react to state changes.",
                    explanation = "React components are JavaScript functions returning JSX. `useState` stores reactive component state, and `useEffect` synchronizes with external APIs or timers.",
                    codeExample = "import { useState } from 'react';\n\nexport function CounterButton({ label = 'Clicks' }) {\n  const [count, setCount] = useState(0);\n  return (\n    <button onClick={() => setCount(c => c + 1)}>\n      {label}: {count}\n    </button>\n  );\n}",
                    codeLanguage = "JavaScript",
                    practiceExercise = "Add a Reset button that calls `setCount(0)`.",
                    practiceHint = "Return a fragment `<>...</>` wrapping both buttons."
                )
            ),
            quiz = listOf(
                QuizQuestion("Which Hook manages local state inside a React function component?", listOf("useMemo", "useState", "useRef", "useContext"), 1, "`useState` returns `[value, setter]` and triggers re-renders.")
            )
        ),
        course(
            id = "nodejs",
            title = "Node.js",
            subtitle = "Fastify APIs, modules, and async I/O",
            difficulty = "Intermediate",
            minutes = 45,
            lang = "JavaScript",
            lessons = listOf(
                LessonContent(
                    id = "node_1",
                    title = "Building a Fastify REST Endpoint",
                    summary = "Create fast non-blocking backend routes with Node.js and Fastify.",
                    explanation = "Node.js runs JavaScript on the server using an event-driven non-blocking I/O loop. Frameworks like Fastify add schema validation and high throughput.",
                    codeExample = "import Fastify from 'fastify';\n\nconst app = Fastify({ logger: true });\n\napp.get('/health', async () => {\n  return { status: 'ok', service: 'devpocket-api' };\n});\n\napp.listen({ port: 3000, host: '0.0.0.0' });",
                    codeLanguage = "JavaScript",
                    practiceExercise = "Add a `POST /snippets` route that reads `request.body` and returns HTTP 201.",
                    practiceHint = "Use `reply.code(201).send(...)`."
                )
            ),
            quiz = listOf(
                QuizQuestion("Why does Node.js handle many concurrent requests efficiently?", listOf("It creates one OS thread per request", "It uses a non-blocking event loop", "It compiles to JVM bytecode", "It disables TCP"), 1, "Node.js uses a single-threaded event loop with non-blocking async I/O.")
            )
        ),
        course(
            id = "rust",
            title = "Rust",
            subtitle = "Ownership, borrowing, Result, and pattern matching",
            difficulty = "Intermediate",
            minutes = 55,
            lang = "Rust",
            lessons = listOf(
                LessonContent(
                    id = "rust_1",
                    title = "Ownership, Borrowing & Result",
                    summary = "Achieve memory safety without a garbage collector.",
                    explanation = "Every value in Rust has a single owner. You can borrow references (`&T` immutable or `&mut T` mutable) without transferring ownership, and errors are handled explicitly via `Result<T, E>`.",
                    codeExample = "fn parse_port(input: &str) -> Result<u16, String> {\n    input.parse::<u16>().map_err(|_| format!(\"Invalid port: {}\", input))\n}\n\nfn main() {\n    match parse_port(\"8080\") {\n        Ok(port) => println!(\"Listening on port {}\", port),\n        Err(err) => eprintln!(\"Error: {}\", err),\n    }\n}",
                    codeLanguage = "Rust",
                    practiceExercise = "Write a function that borrows a `&[i32]` slice and returns the sum.",
                    practiceHint = "Use `slice.iter().sum()`."
                )
            ),
            quiz = listOf(
                QuizQuestion("How many mutable references to the same value can exist at once in Rust?", listOf("Unlimited", "One", "Two", "Zero"), 1, "Rust allows either one mutable reference (`&mut`) or multiple immutable references (`&`).")
            )
        ),
        course(
            id = "go",
            title = "Go",
            subtitle = "Goroutines, channels, structs, and interfaces",
            difficulty = "Intermediate",
            minutes = 45,
            lang = "Go",
            lessons = listOf(
                LessonContent(
                    id = "go_1",
                    title = "Structs, Errors & Goroutines",
                    summary = "Write fast, readable concurrent services in Go.",
                    explanation = "Go keeps syntax minimal: explicit error returns `(value, err)`, lightweight concurrency with `go func()`, and safe communication through channels.",
                    codeExample = "package main\n\nimport \"fmt\"\n\nfunc main() {\n    ch := make(chan string, 1)\n    go func() {\n        ch <- \"Worker finished!\"\n    }()\n    fmt.Println(<-ch)\n}",
                    codeLanguage = "Go",
                    practiceExercise = "Create a `Server` struct with `Host` and `Port` and a `Url()` method.",
                    practiceHint = "Use `func (s Server) Url() string`."
                )
            ),
            quiz = listOf(
                QuizQuestion("Which keyword starts a concurrent goroutine in Go?", listOf("async", "spawn", "go", "thread"), 2, "Prefixing a function call with `go` runs it concurrently as a goroutine.")
            )
        )
    )

    private fun course(
        id: String,
        title: String,
        subtitle: String,
        difficulty: String,
        minutes: Int,
        lang: String,
        lessons: List<LessonContent>,
        quiz: List<QuizQuestion>
    ) = CourseDefinition(id, title, subtitle, difficulty, minutes, lessons, quiz)
}
