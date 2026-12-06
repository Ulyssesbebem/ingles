package com.ulysses.ingles

data class Phrase(val id: String, val en: String, val pt: String)

data class Category(val key: String, val title: String, val emoji: String, val phrases: List<Phrase>)

object Content {
    private fun cat(key: String, title: String, emoji: String, vararg pairs: Pair<String, String>) =
        Category(key, title, emoji, pairs.mapIndexed { i, p -> Phrase("$key-$i", p.first, p.second) })

    val categories: List<Category> = listOf(
        cat(
            "basico", "Primeiros passos", "👋",
            "Hello!" to "Olá!",
            "Good morning." to "Bom dia.",
            "How are you?" to "Como você está?",
            "I'm fine, thank you." to "Estou bem, obrigado.",
            "What's your name?" to "Qual é o seu nome?",
            "My name is Ulysses." to "Meu nome é Ulysses.",
            "Nice to meet you." to "Prazer em te conhecer.",
            "Where are you from?" to "De onde você é?",
            "I'm from Brazil." to "Eu sou do Brasil.",
            "Thank you very much." to "Muito obrigado.",
            "You're welcome." to "De nada.",
            "Excuse me." to "Com licença.",
            "I'm sorry." to "Desculpa.",
            "See you later." to "Até mais tarde.",
            "Goodbye!" to "Tchau!"
        ),
        cat(
            "entender", "Quando não entender", "🤔",
            "I don't understand." to "Eu não entendo.",
            "Can you repeat that, please?" to "Pode repetir, por favor?",
            "Can you speak more slowly?" to "Pode falar mais devagar?",
            "What does this mean?" to "O que isso significa?",
            "How do you say this in English?" to "Como se diz isso em inglês?",
            "I speak a little English." to "Eu falo um pouco de inglês.",
            "I'm learning English." to "Estou aprendendo inglês.",
            "Can you write it down?" to "Pode escrever?",
            "Sorry, what did you say?" to "Desculpa, o que você disse?",
            "I understand now." to "Agora eu entendi."
        ),
        cat(
            "diaadia", "Dia a dia", "☀️",
            "What time is it?" to "Que horas são?",
            "I'm tired today." to "Estou cansado hoje.",
            "What do you do?" to "O que você faz? (trabalho)",
            "I'm an engineer." to "Eu sou engenheiro.",
            "I work at a university." to "Eu trabalho numa universidade.",
            "I live near the beach." to "Eu moro perto da praia.",
            "The weather is nice today." to "O tempo está bom hoje.",
            "It's very hot today." to "Está muito quente hoje.",
            "I like to watch movies." to "Eu gosto de assistir filmes.",
            "What are you doing?" to "O que você está fazendo?",
            "I'm going home." to "Estou indo para casa.",
            "I need to go now." to "Preciso ir agora.",
            "Let's go!" to "Vamos!",
            "Have a good weekend." to "Tenha um bom fim de semana."
        ),
        cat(
            "restaurante", "Restaurante e bar", "🍺",
            "A table for two, please." to "Uma mesa para dois, por favor.",
            "Can I see the menu?" to "Posso ver o cardápio?",
            "What do you recommend?" to "O que você recomenda?",
            "I would like a beer, please." to "Eu gostaria de uma cerveja, por favor.",
            "Water, please." to "Água, por favor.",
            "No ice, please." to "Sem gelo, por favor.",
            "Another one, please." to "Mais uma, por favor.",
            "This is delicious." to "Isto está delicioso.",
            "The check, please." to "A conta, por favor.",
            "Can I pay by card?" to "Posso pagar com cartão?",
            "Is the service included?" to "O serviço está incluído?",
            "Cheers!" to "Saúde!"
        ),
        cat(
            "viagem", "Viagem", "✈️",
            "Where is the bathroom?" to "Onde fica o banheiro?",
            "How much is this?" to "Quanto custa isto?",
            "I have a reservation." to "Eu tenho uma reserva.",
            "Can you help me?" to "Você pode me ajudar?",
            "I need a taxi." to "Eu preciso de um táxi.",
            "Is it far from here?" to "É longe daqui?",
            "Go straight and turn left." to "Siga reto e vire à esquerda.",
            "Where is the train station?" to "Onde fica a estação de trem?",
            "What time does the flight leave?" to "A que horas o voo sai?",
            "One ticket, please." to "Uma passagem, por favor.",
            "Can I have the Wi-Fi password?" to "Pode me passar a senha do Wi-Fi?",
            "I'm just looking, thanks." to "Só estou olhando, obrigado.",
            "I lost my passport." to "Eu perdi meu passaporte."
        ),
        cat(
            "conversa", "Bater papo", "💬",
            "What do you think?" to "O que você acha?",
            "That sounds great." to "Parece ótimo.",
            "Really?" to "Sério?",
            "I think so." to "Acho que sim.",
            "Me too." to "Eu também.",
            "It depends." to "Depende.",
            "No problem." to "Sem problema.",
            "Of course." to "Claro.",
            "How was your day?" to "Como foi o seu dia?",
            "What kind of music do you like?" to "Que tipo de música você gosta?",
            "Can you recommend a good movie?" to "Pode recomendar um bom filme?",
            "I'm looking forward to it." to "Estou ansioso por isso. (no bom sentido)"
        ),
        cat(
            "trabalho", "Trabalho e doutorado", "🎓",
            "I'm a PhD student." to "Sou aluno de doutorado.",
            "I study chemical engineering." to "Eu estudo engenharia química.",
            "My research is about process optimization." to "Minha pesquisa é sobre otimização de processos.",
            "We designed a new reactor." to "Nós projetamos um novo reator.",
            "Let me show you the results." to "Deixe eu te mostrar os resultados.",
            "The experiment worked well." to "O experimento funcionou bem.",
            "Could you send me the paper?" to "Você poderia me enviar o artigo?",
            "Do you have any questions?" to "Vocês têm alguma pergunta?",
            "That's a good question." to "Essa é uma boa pergunta.",
            "I agree with you." to "Eu concordo com você.",
            "I'm not sure about that." to "Não tenho certeza sobre isso.",
            "Let's schedule a meeting." to "Vamos marcar uma reunião.",
            "Thank you for your attention." to "Obrigado pela atenção."
        )
    )

    val all: List<Phrase> = categories.flatMap { it.phrases }

    fun byId(id: String): Phrase? = all.firstOrNull { it.id == id }
}
