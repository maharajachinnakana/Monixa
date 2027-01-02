# Source of packs/english-coach.json. Run: python3 tools/content_coach.py
import json, os, re, sys
def T(teacher, expect, model, tip=""): return {"teacher": teacher, "expect": expect, "model": model, "tip": tip}
S = []
S.append({"id": "introduce-yourself", "title": "Introduce yourself", "intro": "Let's practise a first meeting. Speak in full sentences.", "turns": [
 T("Hello! Nice to meet you. What is your name?", ["my name", "i am", "i'm", "this is"], "My name is Maharaja.", "Start with 'My name is ...' or 'I am ...'."),
 T("Where do you live?", ["live", "from", "munnar", "kerala"], "I live in Munnar, Kerala.", "Use 'live in' for a place. Not 'live at' a town."),
 T("What do you do for work?", ["work", "business", "run", "i am a", "i'm a", "manage"], "I run a tourism business.", "'I run a business' or 'I work as a ...'."),
 T("What do you like to do in your free time?", ["like", "love", "enjoy", "play", "watch", "read", "listen"], "I enjoy listening to music and learning new things.", "After 'enjoy' use the -ing form: enjoy listening."),
]})
S.append({"id": "hotel-booking", "title": "Guest calls to book a room", "intro": "You are at the hotel desk. A guest calls. Be polite and clear.", "turns": [
 T("Hello, I would like to book a room for two nights. Do you have any rooms available?", ["yes", "sure", "available", "we have", "of course"], "Yes, we have rooms available. May I know your dates?", "Polite: 'May I know ...?' or 'Could you tell me ...?'."),
 T("I need the room from Friday to Sunday. How much is it per night?", ["rupees", "rs", "per night", "night", "price", "cost"], "It is three thousand rupees per night.", "Say prices clearly: 'three thousand rupees per night'."),
 T("Does the room have a mountain view?", ["view", "yes", "mountain", "balcony", "window"], "Yes, the room has a beautiful mountain view.", "'has' for one room, 'have' for many rooms."),
 T("Great. Can I pay when I arrive?", ["pay", "arrival", "arrive", "advance", "deposit", "yes"], "Yes, you can pay at check-in. We only need a small advance to confirm.", "'at check-in' = when the guest arrives."),
]})
S.append({"id": "restaurant", "title": "At a restaurant", "intro": "You are ordering food. The teacher is the waiter.", "turns": [
 T("Good evening! Are you ready to order?", ["yes", "ready", "i would like", "i'd like", "can i have", "please"], "Yes, I would like a masala dosa, please.", "'I would like' is more polite than 'I want'."),
 T("Would you like something to drink?", ["water", "tea", "coffee", "juice", "drink", "no", "please"], "I would like a cup of tea, please.", "'a cup of tea', 'a glass of water'."),
 T("Is the food spicy enough for you?", ["spicy", "good", "little", "not", "fine", "perfect"], "It is perfect, thank you. Maybe a little less spicy next time.", "'a little' = some. 'a few' is for countable things."),
 T("Here is your bill.", ["thank", "bill", "card", "cash", "pay", "upi"], "Thank you. Can I pay by UPI?", "'pay by card', 'pay in cash'."),
]})
S.append({"id": "directions", "title": "Asking and giving directions", "intro": "A tourist asks for directions. Help in simple English.", "turns": [
 T("Excuse me, how do I get to the bus stand?", ["straight", "turn", "left", "right", "walk", "go"], "Go straight, then turn left at the signal.", "Directions: go straight, turn left/right, it is on your left."),
 T("How far is it from here?", ["minute", "km", "kilometre", "kilometer", "far", "near", "meter"], "It is about five minutes on foot.", "'on foot' = walking. 'by bus' / 'by auto'."),
 T("Is there an ATM near the bus stand?", ["yes", "no", "near", "opposite", "next", "beside", "atm"], "Yes, there is an ATM next to the bus stand.", "'next to', 'opposite', 'behind', 'in front of'."),
 T("Thank you so much for your help!", ["welcome", "no problem", "pleasure", "anytime", "happy"], "You are welcome! Have a nice day.", "Reply to thanks: 'You're welcome' / 'No problem'."),
]})
S.append({"id": "phone-call", "title": "A business phone call", "intro": "A customer calls your office. Practise a professional call.", "turns": [
 T("Hello, is this Escape Tourisms?", ["yes", "speaking", "this is", "how can i help", "help"], "Yes, this is Escape Tourisms. How can I help you?", "Answer calls: 'Hello, this is ... How can I help you?'."),
 T("I want to know about your Munnar tour packages.", ["package", "tour", "days", "send", "details", "we have", "offer"], "Sure. We have two-day and three-day packages. I can send you the details.", "'I can send you the details' is a helpful offer."),
 T("Please send the details on WhatsApp.", ["whatsapp", "send", "sure", "number", "will", "ok"], "Sure, I will send them on WhatsApp right now.", "'I will ...' for a promise made now."),
 T("Thank you. I will call you back.", ["welcome", "thank", "bye", "sure", "call", "waiting"], "You are welcome. I will wait for your call. Goodbye!", "End calls politely: 'Thank you for calling.'"),
]})
S.append({"id": "daily-talk", "title": "Daily life small talk", "intro": "Friendly chat with a friend. Short natural answers.", "turns": [
 T("Hi! How are you today?", ["fine", "good", "great", "well", "okay", "tired", "busy"], "I am fine, thank you. And you?", "Answer and ask back: 'And you?'."),
 T("What did you do yesterday?", ["yesterday", "i went", "i was", "i did", "i worked", "i met", "i watched"], "Yesterday I worked in the morning and watched a movie at night.", "Past tense: went, worked, watched, met."),
 T("What are you going to do this weekend?", ["going to", "will", "weekend", "plan"], "I am going to visit my family this weekend.", "Plans: 'I am going to + verb'."),
 T("That sounds nice. Have a good day!", ["thank", "you too", "bye", "same"], "Thank you, you too!", "'You too' = same to you."),
]})

R = [
 (r"\bi am \w+ing\b.*\bsince\b", "I have been ...ing for/since ...", "Use present perfect continuous with 'since'"),
 (r"\bi am having (a|an) (car|bike|house|phone|business)\b", "I have a ...", "'have' for ownership is not used in continuous form"),
 (r"\bmy name is (\w+) only\b", "My name is ...", "'only' is not needed in English here"),
 (r"\bi am knowing\b", "I know", "'know' is not used in the -ing form"),
 (r"\b(he|she|it) (don't|have|are|do)\b(?! not)", "he/she/it + doesn't / has / is / does", "Third person singular"),
 (r"\bi (is|has been is)\b", "I am", "'I' goes with 'am'"),
 (r"\b(yesterday|last (night|week|month|year))\b.*\b(i|we|they|he|she) (go|come|eat|see|do|have|buy|meet)\b", "Use past tense: went, came, ate, saw, did, had, bought, met", "Time word shows past"),
 (r"\bmore better\b", "better", "'better' already means more good"),
 (r"\bvery much (good|nice|beautiful)\b", "very good / really nice", "Use 'very' before adjectives, not 'very much'"),
 (r"\bdiscuss about\b", "discuss", "'discuss' needs no 'about'"),
 (r"\bcome (to )?back again\b", "come back", "'back' and 'again' repeat each other"),
 (r"^\s*myself\b", "I ...", "Use 'I' as the subject, not 'myself'"),
 (r"\bprepone\b", "bring forward / move earlier", "'prepone' is mostly Indian English"),
 (r"\bi want to (\w+) you (my|your) (phone|number)\b", "I want to give you my number", "Use 'give' for handing over a number"),
 (r"\bone (\w+) of mine\b", "a friend of mine", "Use 'a', not 'one', for an unspecified friend"),
 (r"\bi am agree\b", "I agree", "'agree' is a verb; no 'am'"),
 (r"\benjoy to (\w+)\b", "enjoy + verb-ing", "After enjoy use -ing (enjoy listening)"),
 (r"\bwhat is your good name\b", "What is your name?", "'good name' is not used in English"),
 (r"\bi have (\d+) years\b", "I am ... years old", "Age uses 'I am X years old'"),
]

pack = {"type": "coach", "id": "english-coach", "version": 1, "scenarios": S,
        "rules": [{"pattern": p, "fix": f, "why": w} for p, f, w in R]}

TESTS = [("I am knowing him", True), ("I know him", False), ("He don't like tea", True), ("He doesn't like tea", False),
         ("I am agree with you", True), ("I agree", False), ("I enjoy to play", True), ("I enjoy playing", False),
         ("Yesterday I go to market", True), ("Yesterday I went to market", False), ("more better", True),
         ("I have 25 years", True), ("I am 25 years old", False), ("I am working here since 2015", True),
         ("Let's discuss about the plan", True), ("my name is Raja only", True), ("Myself Raja", True), ("I did it myself yesterday", False), ("I am going to work", False)]
if __name__ == "__main__":
    bad = 0
    for s, exp in TESTS:
        got = any(re.search(p, s, re.I) for p, _, _ in R)
        if got != exp:
            bad += 1; print("RULE TEST FAIL:", s, got)
    for p, _, _ in R: re.compile(p)
    if bad: sys.exit(1)
    out = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "packs", "english-coach.json")
    json.dump(pack, open(out, "w"), ensure_ascii=False, indent=1)
    print("ok", len(S), "scenarios", len(R), "rules")
