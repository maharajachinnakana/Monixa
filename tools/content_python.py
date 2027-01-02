# Source of packs/python-oop.json. Run:  python3 tools/content_python.py
import json, os, re, sys

L = []
def lesson(id, title, keywords, body, quiz):
    L.append({"id": id, "title": title, "keywords": keywords, "body": body.strip("\n"), "quiz": quiz})
def q(question, options, answer, why):
    return {"q": question, "options": options, "answer": answer, "why": why}

lesson("recap", "Python basics recap", ["basics", "variable", "loop", "function", "if", "list", "dict"], """
OOP-ku munnadi basics oru quick recap.

Variable = oru peru vechu oru value-a store pannuradhu. Python-la type-a neenga ezhuthanum-nu avasiyam illa.

```python
name = "Ravi"
age = 25
marks = [80, 90, 75]
student = {"name": "Ravi", "age": 25}
```

Decision (if) and loop (for):

```python
for m in marks:
    if m >= 80:
        print(m, "good")
    else:
        print(m, "try more")
```

Function = oru velai-a oru peru kuduthu marupadi use panna:

```python
def average(numbers):
    return sum(numbers) / len(numbers)

print(average(marks))
```

Indentation (4 spaces) Python-la romba mukkiyam — adhu thaan block-a theriyaporan.

OOP-la idhe function-um variable-um serndhu oru "object" aagum. Adhu adutha lessons-la.
""", [
    q("Python-la block-a (if, for, def) eppadi kaatturom?", ["Indentation (spaces)", "Curly braces { }", "begin / end words", "Semicolons"], 0, "Python indentation-a use pannum. Usually 4 spaces."),
    q("marks = [80, 90, 75] — idhu enna type?", ["list", "dict", "tuple", "string"], 0, "Square brackets [ ] = list."),
])

lesson("class-object", "Class and object", ["class", "object", "instance", "blueprint", "oops", "oop"], """
Class = oru blueprint (plan). Object = adha vechu senja unmaiyana porul (instance).

Example: "Car" oru class. Un Etios, en Swift — rendum Car class-oda objects.

```python
class Car:
    pass

etios = Car()
swift = Car()
print(type(etios))
print(etios is swift)
```

`Car()` nu ezhudhina oru pudhu object uruvagum. Rendu objects thaniththaniya irukkum (`etios is swift` False).

Ippo class-kku data (attributes) and velai (methods) kudukkalam — adhu next lessons-la.

Remember: class peru Capital letter-la thodangum (Car, BankAccount) — idhu Python convention (PEP 8).
""", [
    q("Class-um object-um: entha statement correct?", ["Class = blueprint, object = adhan instance", "Object = blueprint, class = instance", "Rendum ore thing", "Class function-oda innoru peru"], 0, "Class blueprint; object adhoda real copy."),
    q("Car() nu ezhudhinaal enna aagum?", ["Car class-oda pudhu object uruvagum", "Car class delete aagum", "Error varum", "Car function call aagum"], 0, "Class peru-a call panna pudhu instance varum."),
])

lesson("init-self", "__init__ and self", ["__init__", "self", "constructor", "init", "attribute"], """
`__init__` = object uruvaagum pothu thaanaga odura special method (constructor). Adhula object-oda starting data-va set pannalam.

`self` = "intha object thaan". Method-kku first parameter-a self irukkanum; Python thaanaga anuppum.

```python
class Car:
    def __init__(self, model, fuel):
        self.model = model
        self.fuel = fuel

    def info(self):
        return self.model + " runs on " + self.fuel

etios = Car("Etios GD", "diesel")
print(etios.info())
print(etios.model)
```

`self.model = model` nu ezhudhina, andha object-kku "model" nu oru attribute set aagum. Vera object-kku vera value irukkum.

Common mistake: `self` marandhuttu `model = model` nu ezhudhuradhu — adhu object-la save aagaathu.
""", [
    q("__init__ eppo run aagum?", ["Object create aagum pothu thaanaga", "Program mudiyum pothu", "Method-a call panna", "Import panna"], 0, "Car(...) nu create pannum pothu."),
    q("self enna kudukkum?", ["Current object-a", "Class peru-a", "Parent class-a", "Python module-a"], 0, "self = intha specific object."),
    q("self.model = model — idhu enna pannum?", ["Object-kku model attribute save pannum", "Class-a delete pannum", "Print pannum", "Loop start pannum"], 0, "Object-oda data-va store pannum."),
])

lesson("attributes", "Instance vs class attributes", ["instance attribute", "class attribute", "shared", "counter"], """
Instance attribute = ovvoru object-kkum thaniya (self.x). Class attribute = ella objects-kkum common (class level).

```python
class Car:
    wheels = 4              # class attribute, ellaarukkum same
    count = 0

    def __init__(self, model):
        self.model = model  # instance attribute
        Car.count += 1

a = Car("Etios")
b = Car("Swift")
print(a.wheels, b.wheels)
print(Car.count)
```

`Car.count` ellaa objects-um share pannum, adhanaala 2 nu varum.

Warning: mutable class attribute (list) share aagum — bug-ku kaaranam.

```python
class Bad:
    items = []
    def add(self, x):
        self.items.append(x)

p = Bad(); r = Bad()
p.add(1)
print(r.items)
```

r.items-layum [1] varum, because list class-level. Fix: `self.items = []` in `__init__`.
""", [
    q("Class attribute enna?", ["Ella objects-um share pannum data", "Oru object-kku mattum", "Method peru", "Private data"], 0, "Class level-la define aagum, ellaarum share."),
    q("Mutable class attribute (list) epdi bug-a aagum?", ["Ella objects-um ore list-a share pannum", "Python allow pannaadhu", "List empty-aa aagum", "Speed kuraiyum"], 0, "Fix: self.items = [] __init__-la."),
])

lesson("methods", "Methods: instance, classmethod, staticmethod", ["method", "classmethod", "staticmethod", "cls", "decorator"], """
Moonu vidhamaana methods:

1. Instance method — `self` edukkum, object data-va use pannum.
2. `@classmethod` — `cls` edukkum, class-kku velai (alternate constructor-kku nalladhu).
3. `@staticmethod` — self / cls venaam; class-kulla irukkura normal function.

```python
class Temp:
    def __init__(self, celsius):
        self.celsius = celsius

    def to_f(self):                     # instance
        return self.celsius * 9 / 5 + 32

    @classmethod
    def from_f(cls, f):                 # class
        return cls((f - 32) * 5 / 9)

    @staticmethod
    def is_valid(c):                    # static
        return c >= -273.15

t = Temp.from_f(212)
print(t.celsius, t.to_f(), Temp.is_valid(-300))
```

Rule of thumb: object data venum -> instance; class-a build panna -> classmethod; related helper -> staticmethod.
""", [
    q("Alternate constructor (from_f) kku entha method type?", ["@classmethod", "@staticmethod", "normal instance method", "property"], 0, "cls use panni pudhu object return pannum."),
    q("@staticmethod-la first parameter enna?", ["Onnum fixed illa (self/cls illa)", "self", "cls", "object"], 0, "Static method-kku automatic parameter illa."),
])

lesson("encapsulation", "Encapsulation and property", ["encapsulation", "private", "property", "getter", "setter", "underscore", "_"], """
Encapsulation = data-va paadhugaappa vechukkuradhu; velila irundhu thappa maathaama iruka.

Python-la strict private illa; convention:
- `_x` = "internal, thodaadheenga"
- `__x` = name mangling (`_Class__x` aagum) — accident-a override aagaama

`@property` = method-a attribute maari use panna, validation-oda.

```python
class Account:
    def __init__(self, balance):
        self._balance = 0
        self.balance = balance       # setter-a call pannum

    @property
    def balance(self):
        return self._balance

    @balance.setter
    def balance(self, value):
        if value < 0:
            raise ValueError("balance negative aagaadhu")
        self._balance = value

a = Account(500)
a.balance = 800
print(a.balance)
try:
    a.balance = -5
except ValueError as e:
    print("error:", e)
```

Benefit: later rules maathanumna, `a.balance` usage maathaama class-kulla maathalam.
""", [
    q("Python-la _x (single underscore) enna artham?", ["Internal use convention", "Strict private", "Constant", "Deleted"], 0, "Python strict private illa; idhu oru convention."),
    q("@property yen use pannuvom?", ["Attribute maari access, validation-oda", "Speed-a increase panna", "Class-a delete panna", "Import-kaaga"], 0, "Getter/setter-a clean-a use panna."),
    q("Negative balance set panna try panna enna aagum (example)?", ["ValueError raise aagum", "Silent-a accept aagum", "Program close aagum", "0 aagum"], 0, "Setter-la raise ValueError irukku."),
])

lesson("inheritance", "Inheritance", ["inheritance", "parent", "child", "subclass", "extends", "is-a"], """
Inheritance = child class, parent class-oda features-a free-a edukkum. "IS-A" relation: Diesel car IS-A Car.

```python
class Vehicle:
    def __init__(self, name):
        self.name = name

    def start(self):
        return self.name + " started"

class Car(Vehicle):
    def honk(self):
        return self.name + " says beep"

c = Car("Etios")
print(c.start())
print(c.honk())
print(isinstance(c, Vehicle), issubclass(Car, Vehicle))
```

`class Car(Vehicle)` — brackets-la parent peru. Car-la start() ezhudhalana-um parent-la irundhu varum.

Use inheritance "IS-A" relation irukkum pothu mattum. Illana composition (lesson 11) better.
""", [
    q("class Car(Vehicle) — Vehicle enna?", ["Parent (base) class", "Child class", "Module", "Method"], 0, "Brackets-la irukkuradhu parent."),
    q("Inheritance eppo use pannanum?", ["IS-A relation irukkum pothu", "Ellaa time-um", "HAS-A relation-ku", "Speed-kaaga"], 0, "Car IS-A Vehicle. Engine is NOT a Car, adhu composition."),
])

lesson("super-override", "Method overriding and super()", ["override", "super", "overriding", "parent method"], """
Overriding = child class, parent-oda method-a thaniya maathi ezhudhuradhu. `super()` = parent version-a kooda use panna.

```python
class Vehicle:
    def __init__(self, name):
        self.name = name

    def describe(self):
        return "Vehicle: " + self.name

class Car(Vehicle):
    def __init__(self, name, doors):
        super().__init__(name)      # parent setup
        self.doors = doors

    def describe(self):
        base = super().describe()
        return base + ", doors=" + str(self.doors)

print(Car("Etios", 4).describe())
```

`super().__init__(name)` marandha, parent set panna attributes missing aagum — common bug.

Order: child-la `__init__` override panna parent `__init__`-a super() vazhiya call pannunga.
""", [
    q("super().__init__(name) yen?", ["Parent-oda setup-a run panna", "Child-a delete panna", "Method rename panna", "Error ignore panna"], 0, "Parent attributes set aaga."),
    q("Overriding na enna?", ["Child-la same method peru-la vera logic", "Method delete", "Class rename", "New module"], 0, "Child version parent version-a replace pannum (indha object-kku)."),
])

lesson("polymorphism", "Polymorphism and duck typing", ["polymorphism", "duck typing", "same method", "different"], """
Polymorphism = same method peru, vera vera class-la vera vera velai.

```python
class Dog:
    def speak(self):
        return "Woof"

class Cat:
    def speak(self):
        return "Meow"

class Robot:
    def speak(self):
        return "Beep"

for thing in [Dog(), Cat(), Robot()]:
    print(thing.speak())
```

Rendu classes-kum common parent venaam. "Duck typing": nadakkuradhu, quack pannuradhu = duck. Python `speak()` irukkaa nu mattum paakkum, type paakkaadhu.

Benefit: ovvoru type-kkum `if` ezhudha venaam — pudhu class serthaalum existing loop work aagum.
""", [
    q("Duck typing na enna?", ["Method irundha podhum, type-a paakka maatom", "Duck-a import panradhu", "Type check force panradhu", "Private method"], 0, "Object-ku speak() irukkaa nu mattum paakkum."),
    q("Polymorphism benefit?", ["Pudhu class serthaalum same code work aagum", "Program slow aagum", "Class count kuraiyum", "Inheritance kattaayam"], 0, "Caller code maaradhu."),
])

lesson("dunder", "Special (dunder) methods", ["dunder", "__str__", "__repr__", "__eq__", "__len__", "__add__", "magic method"], """
`__xxx__` methods = "dunder" (double underscore). Python-oda built-in operations-a unga class-kku kathu kudukkum.

```python
class Money:
    def __init__(self, amount):
        self.amount = amount

    def __str__(self):
        return "Rs " + str(self.amount)

    def __repr__(self):
        return "Money(" + repr(self.amount) + ")"

    def __eq__(self, other):
        return isinstance(other, Money) and self.amount == other.amount

    def __add__(self, other):
        return Money(self.amount + other.amount)

    def __lt__(self, other):
        return self.amount < other.amount

a, b = Money(50), Money(70)
print(a + b)
print(a == Money(50), a < b)
print([a, b])
print(sorted([b, a]))
```

`__str__` = user-kaaga print; `__repr__` = developer-kaaga (debug). `__eq__` define pannina `==` work aagum; `__lt__` irundha sorted() work aagum.
""", [
    q("print(obj) entha method-a use pannum?", ["__str__", "__init__", "__del__", "__add__"], 0, "__str__ illana __repr__-a fall back pannum."),
    q("a + b work aaga entha method venum?", ["__add__", "__plus__", "__sum__", "__append__"], 0, "Operator + = __add__."),
    q("sorted() objects-a order panna entha method venum (minimum)?", ["__lt__", "__str__", "__init__", "__len__"], 0, "Sorting less-than comparison use pannum."),
])

lesson("composition", "Composition (HAS-A)", ["composition", "has-a", "aggregation", "engine", "delegation"], """
Composition = oru object-kulla innoru object-a vechukkuradhu. "HAS-A": Car HAS-A Engine.

```python
class Engine:
    def __init__(self, cc):
        self.cc = cc
        self.running = False

    def start(self):
        self.running = True
        return "engine " + str(self.cc) + "cc started"

class Car:
    def __init__(self, model, engine):
        self.model = model
        self.engine = engine          # HAS-A

    def start(self):
        return self.model + ": " + self.engine.start()

print(Car("Etios GD", Engine(1364)).start())
```

Rule: "Favour composition over inheritance". Inheritance tight coupling; composition flexible — engine-a maathi pudhusa vechalam.

Car IS-A Engine nu sonna thappu — adhu inheritance-kku illa.
""", [
    q("Car ↔ Engine relation?", ["HAS-A (composition)", "IS-A (inheritance)", "No relation", "Static"], 0, "Car-kku engine irukku."),
    q("'Favour composition over inheritance' yen?", ["Flexible, loose coupling", "Speed-a", "Short code", "Python rule"], 0, "Parts-a easy-a maathalam."),
])

lesson("abstract", "Abstract classes (abc)", ["abstract", "abc", "abstractmethod", "interface"], """
Abstract class = "idhu template mattum; neenga directly object pannaadheenga; child-la ithu kandippa ezhudhanum".

```python
from abc import ABC, abstractmethod

class Shape(ABC):
    @abstractmethod
    def area(self):
        ...

class Square(Shape):
    def __init__(self, s):
        self.s = s
    def area(self):
        return self.s * self.s

print(Square(4).area())
try:
    Shape()
except TypeError as e:
    print("cannot:", e)
```

Child `area()` ezhudhalana, adhuvum object create panna mudiyaadhu (TypeError).

Use: team-la "ellaa shapes-kum area() irukkanum" nu rule force panna.
""", [
    q("Abstract class-a direct-a instantiate panna enna aagum?", ["TypeError", "Work aagum", "None return aagum", "Child create aagum"], 0, "Abstract methods irukkum pothu object create panna mudiyaadhu."),
    q("@abstractmethod sollradhu?", ["Child class kandippa implement pannanum", "Method private", "Method static", "Method delete"], 0, "Contract force panna."),
])

lesson("dataclass", "Dataclasses", ["dataclass", "dataclasses", "field", "frozen"], """
Dataclass = data mattum vachirukkura class-kku `__init__`, `__repr__`, `__eq__` thaanaga ezhudhidum.

```python
from dataclasses import dataclass, field

@dataclass
class Part:
    name: str
    price: float
    tags: list = field(default_factory=list)

p = Part("Clutch plate", 2500.0)
print(p)
print(p == Part("Clutch plate", 2500.0))
```

`field(default_factory=list)` — mutable default-a safe-a kudukka (lesson 4 bug avoid).

`@dataclass(frozen=True)` — object create aana apparam maathaama lock.
""", [
    q("Dataclass enna thaanaga ezhudhum?", ["__init__, __repr__, __eq__", "Database table", "Tests", "Imports"], 0, "Boilerplate kuraikkum."),
    q("Mutable default (list) dataclass-la epdi kudukkanum?", ["field(default_factory=list)", "tags: list = []", "tags = list", "Kudukka koodaadhu"], 0, "Direct [] default Python dataclass-la error-a thookkum."),
])

lesson("exceptions", "Custom exceptions", ["exception", "try", "except", "raise", "custom error", "finally"], """
Exception = program-la error-a handle panna. Own problem-kku own exception class ezhudhalam (inheritance use).

```python
class InsufficientFunds(Exception):
    def __init__(self, needed):
        super().__init__("Need " + str(needed) + " more")
        self.needed = needed

def withdraw(balance, amount):
    if amount > balance:
        raise InsufficientFunds(amount - balance)
    return balance - amount

try:
    withdraw(100, 250)
except InsufficientFunds as e:
    print("Sorry:", e, e.needed)
finally:
    print("done")
```

`finally` error irundhaalum illaatiyum run aagum (file close, cleanup).

Tip: `except:` (empty) use pannaadheenga — ella errors-um silent-a vizhunguvum. Specific exception pidinga.
""", [
    q("Custom exception-kku entha class-a inherit pannanum?", ["Exception", "object only", "str", "int"], 0, "Exception-la irundhu inherit."),
    q("finally block eppo run aagum?", ["Error irundhaalum illaatiyum", "Error irundha mattum", "Error illana mattum", "Never"], 0, "Cleanup-kku."),
])

lesson("mini-project", "Mini project: Garage manager", ["project", "practice", "garage", "bank account", "example"], """
Ellaa concepts-um serthu oru chinna program.

```python
from dataclasses import dataclass

class NotEnoughStock(Exception):
    pass

@dataclass
class Part:
    name: str
    price: float
    stock: int = 0

class Garage:
    def __init__(self):
        self._parts = {}

    def add(self, part):
        self._parts[part.name] = part

    def sell(self, name, qty):
        part = self._parts[name]
        if qty > part.stock:
            raise NotEnoughStock(name)
        part.stock -= qty
        return part.price * qty

    def __len__(self):
        return len(self._parts)

g = Garage()
g.add(Part("Oil filter", 250.0, 10))
print(len(g))
print(g.sell("Oil filter", 3))
try:
    g.sell("Oil filter", 50)
except NotEnoughStock as e:
    print("stock illa:", e)
```

Practice: (1) `__str__` serthunga, (2) `Garage`-kku `total_value()` method ezhudhunga, (3) `Part`-ku `Tyre` child class (size attribute) senju paarunga.

Idhu unga Escape Tourisms-kum maathalam: Booking, Customer, Trip classes.
""", [
    q("Garage class-la _parts yen underscore-oda?", ["Internal data, velila thodaadha", "Python requirement", "Constant", "Method"], 0, "Encapsulation convention."),
    q("len(g) work aaga enna venum?", ["__len__ method", "length attribute", "size()", "__size__"], 0, "len() = __len__."),
])

lesson("tips", "Common OOP mistakes and habits", ["mistakes", "best practice", "tips", "pep8", "debug", "testing"], """
Beginners-ku common thappugal:

1. `self` marandhuduradhu (method-la parameter-um, attribute-um).
2. Mutable default arguments: `def f(x, items=[])` — bug. `items=None` vechu ullae `items = []`.
3. Parent `__init__`-a super() vazhiya call pannaama irukkuradhu.
4. Ella idathilum inheritance. Mudhalla "HAS-A" nu yosinga.
5. Perisa class — onnu onnu velai mattum (single responsibility).

Good habits:
- Class peru `CamelCase`, method `snake_case`.
- Chinna classes; meaningful names.
- `print(obj)`-kaaga `__repr__` ezhudhunga — debug easy.
- Test: `assert` illa `unittest`/`pytest` — class-a ezhudhina udane oru test.

Practice plan: dhinam 30 minutes — oru lesson, oru chinna exercise, 'quiz me python' nu sollunga.
""", [
    q("def f(x, items=[]) — enna problem?", ["List ellaa calls-um share aagum", "Syntax error", "Speed kammi", "Nothing"], 0, "Default value function define aagum pothu oru dhadava create aagum."),
    q("Class peru convention?", ["CamelCase", "snake_case", "UPPER", "camelCase first small"], 0, "PEP 8: classes CamelCase."),
])

pack = {"type": "teach", "id": "python-oop", "title": "Python — OOP", "topic": "python", "version": 1, "lessons": L}

def run_blocks():
    bad = 0
    for les in L:
        blocks = re.findall(r"```python\n(.*?)```", les["body"], re.S)
        ns = {"__name__": "__main__"}
        for b in blocks:
            try:
                import io, contextlib
                buf = io.StringIO()
                with contextlib.redirect_stdout(buf):
                    exec(compile(b, les["id"], "exec"), ns)
            except Exception as e:
                bad += 1
                print("FAIL", les["id"], repr(e))
    return bad

if __name__ == "__main__":
    bad = run_blocks()
    for les in L:
        for qq in les["quiz"]:
            assert qq["answer"] < len(qq["options"])
    if bad:
        sys.exit(1)
    out = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "packs", "python-oop.json")
    json.dump(pack, open(out, "w"), ensure_ascii=False, indent=1)
    print("ok", len(L), "lessons")
