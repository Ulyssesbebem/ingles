package com.ulysses.ingles

/**
 * Histórias adaptadas para nível básico/intermediário.
 * {palavra|tradução} marca uma palavra-chave (aparece em negrito, já com tradução).
 */
data class Story(
    val id: String,
    val title: String,
    val titlePt: String,
    val author: String,
    val level: String,
    val paragraphs: List<String>
)

class ParsedParagraph(val text: String, val keys: List<IntRange>)

object Stories {

    val all: List<Story> = listOf(
        Story(
            "raposa", "The Fox and the Grapes", "A Raposa e as Uvas", "Esopo (adaptado)", "Fácil",
            listOf(
                "It is a hot day in summer. A {hungry|faminta} fox walks in the {forest|floresta}. She is looking for food.",
                "Then she sees a big {tree|árvore}. On the tree there are {grapes|uvas}, purple and {sweet|doces}. \"Oh, I want those grapes!\" says the fox.",
                "But the grapes are very {high|alto}. The fox {jumps|pula}, but she cannot {reach|alcançar} them. She jumps again and again. Now she is {tired|cansada}.",
                "Finally, the fox stops. She walks away and says: \"Those grapes are {sour|azedas}. I don't want them!\"",
                "Moral: it is easy to say you don't want something when you cannot have it."
            )
        ),
        Story(
            "lobo", "The Boy Who Cried Wolf", "O Menino que Gritava Lobo", "Esopo (adaptado)", "Fácil",
            listOf(
                "There is a young {shepherd|pastor} in a small {village|vila}. Every day he takes the {sheep|ovelhas} to the hill. He is {bored|entediado}.",
                "One day he has an idea. He {shouts|grita}: \"Wolf! Wolf! A {wolf|lobo} is eating the sheep!\" The people of the village run up the hill to help him. But there is no wolf. The boy {laughs|ri}.",
                "The next week, he does the same thing. Again the people run to help, and again there is no wolf. Now they are {angry|bravos}.",
                "Then, one evening, a real wolf comes out of the forest. The boy is {scared|assustado}. \"Wolf! Wolf! Please help me!\" he shouts. But nobody comes. Nobody {believes|acredita} him anymore.",
                "Moral: nobody believes a {liar|mentiroso}, even when he tells the {truth|verdade}."
            )
        ),
        Story(
            "praia", "A Saturday at the Beach", "Um Sábado na Praia", "História original", "Fácil",
            listOf(
                "On Saturday, Ana and her brother Pedro go to the beach. The sun is hot and the sky is {blue|azul}.",
                "They put their {towels|toalhas} on the {sand|areia} near the water. Pedro opens a big {umbrella|guarda-sol}. Ana puts on {sunscreen|protetor solar}.",
                "A man walks on the beach and sells cold drinks and {corn|milho}. Pedro buys two coconut waters. \"How much is it?\" he asks. \"Ten reais,\" says the man.",
                "In the afternoon, some friends arrive with a ball. They play football on the sand. Ana scores two {goals|gols}! Everybody {cheers|comemora}.",
                "When the sun goes down, the sky turns orange and pink. Ana and Pedro sit and watch the {waves|ondas}. \"This is the best day of the week,\" says Ana."
            )
        ),
        Story(
            "reator", "The New Reactor", "O Novo Reator", "História original", "Médio",
            listOf(
                "Carlos works in the {workshop|oficina} of a university. Researchers come to him with ideas, and he turns their ideas into real {equipment|equipamento}.",
                "One Monday, a {researcher|pesquisadora} named Dr. Silva comes in with a drawing. \"I need a small reactor,\" she says. \"It must hold high {pressure|pressão} and high {temperature|temperatura}.\"",
                "Carlos studies the drawing carefully. \"The idea is good,\" he says, \"but the walls are too {thin|finas}. With this pressure, the steel can {fail|falhar}. We need thicker walls and a safety {valve|válvula}.\"",
                "Dr. Silva agrees. Carlos makes new {calculations|cálculos} and a new design on the computer. Then he cuts the {steel|aço}, welds the parts and {tests|testa} every joint with water first.",
                "After three weeks, the reactor is ready. They test it together in the lab. The pressure goes up slowly, and everything works. Dr. Silva smiles. \"Thank you, Carlos. My {experiment|experimento} can start tomorrow!\""
            )
        ),
        Story(
            "usher", "The Fall of the House of Usher", "A Queda da Casa de Usher", "Edgar Allan Poe (adaptado)", "Médio",
            listOf(
                "It was a dark, quiet day in autumn. I was {riding|cavalgando} my horse alone, and in the evening I arrived at the House of Usher. When I saw the old house, a {feeling|sentimento} of {sadness|tristeza} filled my heart.",
                "The walls were grey, and the windows looked like empty eyes. A thin {crack|rachadura} ran down the front of the house, from the roof to the dark {lake|lago} below.",
                "Roderick Usher was my friend from school. He wrote me a letter: he was sick, and he needed me. When I saw him, I was {surprised|surpreso}. His face was {pale|pálido} like paper, and his eyes were full of fear.",
                "\"This house has a {strange|estranho} power over my mind,\" he told me. \"I cannot {escape|escapar} it.\" His sister, Madeline, was also very sick. She walked slowly through the rooms like a {ghost|fantasma}.",
                "A few days later, Roderick told me that Madeline was dead. We put her body in a room under the house and closed the {heavy|pesada} door. But Roderick became more and more nervous. He did not sleep. He listened to every sound.",
                "One stormy night, we heard a noise under the house. Then steps on the {stairs|escada}. The door opened, and there was Madeline in her white dress. She was alive! We had {buried|enterrado} her alive. She fell on her brother, and both of them died on the floor.",
                "I ran out of the house into the storm. When I looked back, the crack in the wall grew bigger and bigger. The House of Usher fell into the dark lake, and the water closed over it {forever|para sempre}."
            )
        ),
        Story(
            "coracao", "The Tell-Tale Heart", "O Coração Delator", "Edgar Allan Poe (adaptado)", "Médio",
            listOf(
                "It is true! I am nervous, very nervous. But why do you say that I am {mad|louco}? Listen, and I will tell you my story calmly.",
                "I lived with an old man. I loved him. He never hurt me. But he had one eye like the eye of a {vulture|abutre}: pale blue, with a thin film over it. When that eye looked at me, my blood became cold. So I decided to kill the old man and free myself from the eye forever.",
                "Every night, at {midnight|meia-noite}, I opened his door very slowly. I put my {lantern|lanterna} inside, and a thin ray of light fell on the eye. For seven nights the eye was closed, so I could not do it.",
                "On the eighth night, the old man woke up. \"Who's there?\" he cried. I did not move. Then I heard a low sound, like a watch inside cotton. It was the old man's {heart|coração}, beating with fear. It beat louder and louder. I jumped into the room and killed him. Then I {hid|escondi} the body under the {floor|chão}.",
                "At four in the morning, three {policemen|policiais} knocked at the door. A {neighbor|vizinho} had heard a {scream|grito}. I smiled and invited them in. I was calm. We sat in the old man's room, right above the body.",
                "But soon I heard a sound in my ears: a low, quick sound, like a watch inside cotton. It grew louder and louder. The policemen talked and smiled. Did they hear it? They heard it! They were laughing at me! \"Stop!\" I screamed. \"I {admit|confesso} it! Tear up the floor! It is the beating of his terrible heart!\""
            )
        ),
        Story(
            "holmes", "The Red-Headed League", "A Liga dos Cabeças Vermelhas", "Arthur Conan Doyle (adaptado)", "Médio",
            listOf(
                "One morning, a man with bright red hair came to visit Sherlock Holmes. His name was Jabez Wilson, and he had a small {shop|loja} in London.",
                "\"I saw an {advertisement|anúncio} in the newspaper,\" said Mr. Wilson. \"It said: the Red-Headed League pays four pounds a week to a man with red hair, for very easy work.\" He went to the office, and they gave him the job.",
                "The work was strange. Every day, from ten to two, he sat in an office and copied a big book by hand. He could not leave the office. He did this for eight weeks, and they paid him well. Then one day the door was {locked|trancada}, with a small note: \"The Red-Headed League is closed.\"",
                "Holmes smiled. \"This is a very {interesting|interessante} case,\" he said. He asked about Mr. Wilson's young {assistant|assistente}, a man who worked for very little money and liked to spend time in the {basement|porão}.",
                "Holmes went to the shop and looked at the street. Behind the shop there was a big {bank|banco}. Now he understood everything.",
                "That night, Holmes, Dr. Watson and the police waited in the dark inside the bank. At midnight, a stone in the floor moved. The assistant came up from a {tunnel|túnel}! He was a famous {thief|ladrão}. The Red-Headed League was only a {trick|truque} to keep Mr. Wilson away from his shop while the thief dug the tunnel. The police caught him, and the bank's gold was safe."
            )
        )
    )

    private val markup = Regex("\\{([^|}]+)\\|([^}]+)\\}")
    val wordRegex = Regex("[A-Za-z]+(?:'[A-Za-z]+)?")

    fun parse(raw: String, glossary: MutableMap<String, String>): ParsedParagraph {
        val sb = StringBuilder()
        val keys = ArrayList<IntRange>()
        var last = 0
        for (m in markup.findAll(raw)) {
            sb.append(raw, last, m.range.first)
            val word = m.groupValues[1]
            val start = sb.length
            sb.append(word)
            keys.add(start until sb.length)
            glossary[word.lowercase()] = m.groupValues[2]
            last = m.range.last + 1
        }
        sb.append(raw, last, raw.length)
        return ParsedParagraph(sb.toString(), keys)
    }

    fun plainText(story: Story): String = story.paragraphs.joinToString(" ") { parse(it, HashMap()).text }

    fun minutes(story: Story): Int {
        val words = wordRegex.findAll(plainText(story)).count()
        return maxOf(1, (words + 90) / 100)
    }

    fun keywordCount(story: Story): Int = story.paragraphs.sumOf { markup.findAll(it).count() }
}
