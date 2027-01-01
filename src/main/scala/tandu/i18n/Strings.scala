package tandu.i18n

final case class Strings(
    appTitle: String,
    tagline: String,
    common: Strings.Common,
    home: Strings.Home,
    sides: Strings.Sides,
    filters: Strings.Filters,
    about: Strings.About,
    installHelp: Strings.InstallHelp,
    menu: Strings.Menu,
    mode: Strings.Mode,
    printable: Strings.Printable,
    timer: Strings.Timer,
    paint: Strings.Paint,
    offline: Strings.Offline,
    ticTacToe: Strings.TicTacToe,
    rollAndDraw: Strings.RollAndDraw,
    dotsAndBoxes: Strings.DotsAndBoxes,
    paperSoccer: Strings.PaperSoccer,
    fourInARow: Strings.FourInARow,
    battleships: Strings.Battleships,
    wordAssociation: Strings.WordAssociation,
    categoriesGame: Strings.Categories,
    solitaire: Strings.Solitaire,
    memory: Strings.Memory,
    hangman: Strings.Hangman,
    checkers: Strings.Checkers,
    chess: Strings.Chess,
    twentyQuestions: Strings.TwentyQuestions,
    storyBuilding: Strings.StoryBuilding,
    lastLetter: Strings.LastLetter,
    wouldYouRather: Strings.WouldYouRather,
    dice: Strings.Dice,
    sudoku: Strings.Sudoku,
    minesweeper: Strings.Minesweeper,
    wordBuilder: Strings.WordBuilder,
    mathPractice: Strings.MathPractice,
    clock: Strings.Clock,
    reading: Strings.Reading,
    memoryChain: Strings.MemoryChain,
    iSpy: Strings.ISpy,
    maze: Strings.Maze,
    wordSearch: Strings.WordSearch,
    guideRobot: Strings.GuideRobot,
    freezeDance: Strings.FreezeDance,
    hotPotato: Strings.HotPotato,
    activeGames: Strings.ActiveGames,
    jigsaw: Strings.Jigsaw,
    drawAndGuess: Strings.DrawAndGuess,
    dotToDot: Strings.DotToDot,
    letterTracing: Strings.LetterTracing,
    seekAndFind: Strings.SeekAndFind,
    workbook: Strings.Workbook,
    catalog: Strings.Catalog
)

object Strings:

  /** "1 page", "2 pages": the number, then the word in the singular for
    * one and in the plural for all other numbers. */
  private def counted(one: String, many: String)(n: Int): String =
    s"$n ${if n == 1 then one else many}"

  /** French: 0 and 1 take the singular. */
  private def countedFr(one: String, many: String)(n: Int): String =
    s"$n ${if n <= 1 then one else many}"

  /** Polish: one; few for 2–4, 22–24, … (not 12–14); many for all other
    * numbers. */
  private def countedPl(one: String, few: String, many: String)(n: Int): String =
    val word =
      if n == 1 then one
      else if n % 10 >= 2 && n % 10 <= 4 && !(n % 100 >= 12 && n % 100 <= 14) then few
      else many
    s"$n $word"

  final case class Common(
      back: String,
      playAgain: String,
      youWin: String,
      draw: String,
      player1: String,
      player2: String,
      confirm: String,
      close: String
  )

  final case class Home(
      suggestActivity: String,
      suggestAnother: String,
      spinning: String,
      tools: String,
      activities: String,
      installApp: String
  )

  /** The two sides of the app: Home's two cards, the hub titles, the
    * switch between the hubs and the cross links on an activity page. */
  final case class Sides(
      play: String,
      print: String,
      /** The line under "Play" on Home. */
      playDesc: String,
      /** The line under "Print" on Home. */
      printDesc: String,
      /** The link from the play side of an activity to its print page. */
      alsoPrintable: String,
      /** The link from a print page to the play side of the activity. */
      alsoPlayable: String,
      /** The accessible name of the switch between the hubs. */
      switchLabel: String
  )

  final case class Filters(
      games: String,
      move: String,
      learn: String,
      solo: String,
      two: String,
      group: String,
      onTheGo: String,
      favourites: String,
      addToFavourites: String,
      removeFromFavourites: String,
      noFavouritesYet: String,
      searchPlaceholder: String,
      noMatches: String,
      hide: String,
      unhide: String,
      showHidden: String
  )

  final case class About(
      open: String,
      title: String,
      body: String,
      privacy: String
  )

  /** Shown on iOS, where there is no install prompt — the user must add the
    * app to the home screen manually from Safari. */
  final case class InstallHelp(
      title: String,
      body: String
  )

  final case class Menu(
      open: String,
      feedback: String,
      language: String,
      readAloud: String
  )

  final case class Mode(
      choose: String,
      inApp: String,
      offline: String,
      lichess: String,
      external: String,
      p2p: String,
      experimentalBadge: String,
      experimentalWarning: String
  )

  final case class Printable(
      print: String,
      blackAndWhite: String,
      /** The hint of the black-and-white switch in the print window of the
        * catalog: the switch is one setting for all printing. */
      blackAndWhiteHint: String,
      /** The label of the level choice (the presets) of a sheet. */
      level: String,
      /** The fold with all the settings of a sheet in the sheet panel, and
        * its note when the settings are not a level. */
      changeSettings: String,
      ownSettings: String,
      pages: String,
      custom: String,
      answers: String,
      enlarge: String,
      /** The print code of a sheet: the chip label and the footer of each
        * page ("Code 7K2Q"). */
      code: String,
      /** The help text of the code chip and the label of its field. */
      codeEdit: String,
      /** The message for a typed code that is not a code. */
      codeInvalid: String,
      /** The label of a page in the preview: "Page 2 of 4". */
      pageOf: (Int, Int) => String,
      /** The fold with the rules of an activity in the sheet panel. */
      howToPlay: String,
      /** The print window of a book: new pages for the whole book, the
        * label of the book code, and its help text. */
      newPages: String,
      bookCode: String,
      bookCodeHint: String
  )

  final case class Timer(
      name: String,
      description: String,
      start: String,
      pause: String,
      restart: String
  )

  final case class Paint(
      name: String,
      description: String,
      clear: String
  )

  final case class DrawAndGuess(
      name: String,
      description: String,
      handoff: String,
      showWord: String,
      yourWordIs: String,
      secretHint: String,
      startDrawing: String,
      peek: String,
      guessed: String,
      giveUp: String,
      theWordWas: String,
      nextRound: String
  )

  final case class Materials(
      paperPen: String,
      printer: String,
      scissors: String,
      laminatorOptional: String,
      deck52: String,
      chessBoard: String,
      checkersBoard: String,
      board: String,
      none: String
  )

  final case class Rules(
      title: String,
      lines: List[String]
  )

  final case class BattleshipsOff(
      printTitle: String,
      ownLabel: String,
      enemyLabel: String,
      rules: Rules,
      modeAsk: String,
      sheetRule: String,
      form: BattleshipsForm
  )

  /** The labels of the Battleships sheet form. `placedShort` follows the
    * ship count in the workbook row label. */
  final case class BattleshipsForm(
      board: String,
      ships: String,
      placed: String,
      placedShort: String,
      newPlacement: String,
      presetEasy: String,
      presetMedium: String,
      presetHard: String
  )

  final case class MemoryOff(
      printTitle: String,
      cutHint: String,
      rules: Rules,
      form: MemoryForm
  )

  /** The labels of the Memory sheet form and of the back page. */
  final case class MemoryForm(
      pairs: String,
      backSide: String,
      newSet: String,
      /** The title of a back page. */
      backTitle: String,
      /** The note at the bottom of a back page. */
      backNote: String
  )

  final case class HangmanOff(
      keeperTitle: String,
      keeperHint: String,
      reveal: String,
      hide: String,
      tap: String,
      categorySetting: String,
      categoryAny: String,
      categoryAnimals: String,
      categoryFoods: String,
      categoryCountries: String,
      drawHint: String,
      rules: Rules,
      gallowsTitle: String
  )

  final case class ChessOff(
      rules: Rules,
      pieces: Rules,
      specials: Rules,
      printTitle: String,
      lichessLabel: String
  )

  final case class TicTacToeOff(
      rules: Rules,
      gomokuTipTitle: String,
      gomokuTip: String
  )

  final case class FourInARowOff(
      rules: Rules
  )

  final case class SolitaireOff(
      rules: Rules,
      setupExample: String
  )

  final case class CategoriesOff(
      printTitle: String,
      categoriesLabel: String,
      scoresLabel: String,
      totalLabel: String,
      curatedNote: String,
      rules: Rules,
      form: CategoriesForm
  )

  final case class CategoriesForm(
      categories: String,
      basic: String,
      mixed: String,
      rounds: String,
      newSet: String
  )

  final case class CheckersOff(
      rules: Rules,
      lichessLabel: String
  )

  final case class SudokuOff(
      printTitle: String,
      sheetHint: String,
      form: SudokuForm,
      rules: Rules
  )

  /** Labels of the Sudoku sheet builder form (print mode). */
  final case class SudokuForm(
      size: String,
      symbols: String,
      symbolsShapes: String,
      symbolsDigits: String,
      level: String,
      perPage: String
  )

  final case class MazeOff(
      printTitle: String,
      sheetHint: String,
      form: MazeForm,
      rules: Rules
  )

  /** Labels of the maze sheet builder form (print mode). */
  final case class MazeForm(
      size: String,
      loops: String,
      loopsOff: String,
      loopsFew: String,
      loopsMany: String,
      perPage: String,
      style: String,
      styleWinding: String,
      styleBalanced: String,
      styleBranchy: String,
      shapes: String,
      shapeAll: String,
      shapeSquare: String,
      shapeCircle: String,
      shapeHex: String
  )

  final case class DotToDotOff(
      printTitle: String,
      sheetHint: String,
      rules: Rules
  )

  final case class WordSearchOff(
      printTitle: String,
      sheetHint: String,
      wordsLabel: String,
      form: WordSearchForm,
      rules: Rules
  )

  /** Labels of the Word Search sheet builder form (print mode). */
  final case class WordSearchForm(
      perPage: String,
      size: String,
      words: String,
      directions: String,
      diagonal: String,
      backwards: String
  )

  final case class GuideRobotOff(
      printTitle: String,
      sheetHint: String,
      writeLabel: String,
      form: GuideRobotForm,
      rules: Rules
  )

  /** Labels of the Guide Robot sheet builder form (print mode), and the
    * words of the command key and the "Where does it stop?" boards. */
  final case class GuideRobotForm(
      tasks: String,
      taskWrite: String,
      taskStop: String,
      perPage: String,
      size: String,
      commands: String,
      arrows: String,
      turns: String,
      walls: String,
      star: String,
      length: String,
      keyForward: String,
      keyLeft: String,
      keyRight: String,
      stopLabel: String
  )

  final case class SeekAndFindOff(
      printTitle: String,
      countPrintTitle: String,
      sheetHint: String,
      findLabel: String,
      countLabel: String,
      countSheetName: String,
      form: SeekAndFindForm,
      rules: Rules
  )

  /** Labels of the sheet builder form (print mode). */
  final case class SeekAndFindForm(
      task: String,
      taskFind: String,
      taskCount: String,
      theme: String,
      themeAll: String,
      kinds: String,
      perKind: String,
      extras: String,
      layout: String,
      tidy: String,
      mixed: String,
      wild: String,
      lookAlikes: String,
      showCounts: String,
      answer: String,
      answerCircle: String,
      answerWrite: String,
      countWriteTitle: String,
      countWriteLabel: String
  )

  final case class Offline(
      materials: Materials,
      battleships: BattleshipsOff,
      memory: MemoryOff,
      hangman: HangmanOff,
      chess: ChessOff,
      ticTacToe: TicTacToeOff,
      fourInARow: FourInARowOff,
      solitaire: SolitaireOff,
      categories: CategoriesOff,
      checkers: CheckersOff,
      sudoku: SudokuOff,
      maze: MazeOff,
      dotToDot: DotToDotOff,
      wordSearch: WordSearchOff,
      guideRobot: GuideRobotOff,
      seekAndFind: SeekAndFindOff
  )

  final case class TttVariant(name: String, description: String)

  /** Roll and draw: a print-only sheet. The child rolls a real die for
    * each row of a chart and draws the part with the same number. */
  final case class RollAndDraw(
      name: String,
      /** The label of the theme row in the form. */
      theme: String,
      /** The header of the column of row names, over the die faces. */
      roll: String,
      /** The line over the chart on the sheet. */
      note: String,
      /** The button that makes new charts. */
      newChart: String,
      rows: RollRows,
      monster: RollTheme,
      robot: RollTheme,
      alien: RollTheme,
      rules: Rules
  )

  /** The names of the rows of the chart. */
  final case class RollRows(body: String, eyes: String, mouth: String, arms: String, legs: String, top: String)

  /** The texts of one theme: its name in the form, the sheet title, the
    * label of the drawing frame and the start of the name line. */
  final case class RollTheme(name: String, title: String, frame: String, named: String)

  /** Dots and boxes: a print-only sheet of blank boards. `note` is the
    * rules line over the boards. */
  final case class DotsAndBoxes(name: String, note: String, rules: Rules)

  /** Paper soccer: a print-only sheet of blank fields. `field` labels the
    * size row in the form; `note` is the rules line over the fields. */
  final case class PaperSoccer(name: String, field: String, note: String, rules: Rules)

  final case class TicTacToe(
      name: String,
      description: String,
      turn: String,
      wins: String,
      chooseVariant: String,
      changeVariant: String,
      classic: TttVariant,
      gomoku: TttVariant,
      form: TttForm
  )

  /** The labels of the Tic-tac-toe / Gomoku sheet form, also used by the
    * other board sheets. `boardCount` is "4 boards" in the workbook row
    * label, with the plural form of the language. */
  final case class TttForm(
      game: String,
      ticTacToe: String,
      gomoku: String,
      boardsPerPage: String,
      board: String,
      boardCount: Int => String
  )

  final case class FourInARow(
      name: String,
      description: String,
      turn: String,
      wins: String,
      chooseOpponent: String,
      changeOpponent: String,
      friend: TttVariant,
      computer: TttVariant,
      you: String,
      thinking: String,
      computerWins: String
  )

  final case class BattleshipsP2P(
      title: String,
      intro: String,
      create: String,
      join: String,
      connect: String,
      shareCode: String,
      enterCode: String,
      waiting: String,
      yourTurn: String,
      opponentTurn: String,
      waitingShot: String,
      waitingResolve: String,
      youWin: String,
      youLose: String
  )

  final case class Battleships(
      name: String,
      description: String,
      yourTurn: String,
      fireAt: String,
      hit: String,
      miss: String,
      sunk: String,
      allSunk: String,
      showMyBoard: String,
      hideMyBoard: String,
      enemyBoard: String,
      endTurn: String,
      p2p: BattleshipsP2P
  )

  final case class WordAssociation(
      name: String,
      description: String,
      hint: String,
      nextWord: String
  )

  final case class Categories(
      name: String,
      description: String,
      hint: String,
      next: String,
      // Spoken-only connector, read as "{category} {startingWith} {letter}"
      // e.g. "Vegetables starting with letter J"
      startingWith: String
  )

  final case class Solitaire(
      name: String,
      description: String,
      undo: String,
      newGame: String
  )

  final case class MemoryVariant(name: String, description: String)

  final case class Memory(
      name: String,
      description: String,
      turn: String,
      wins: String,
      chooseVariant: String,
      changeVariant: String,
      easy: MemoryVariant,
      medium: MemoryVariant,
      hard: MemoryVariant
  )

  final case class Hangman(
      name: String,
      description: String,
      livesLeft: String,
      newWord: String,
      youWon: String,
      youLost: String
  )

  final case class Checkers(
      name: String,
      description: String,
      turn: String
  )

  final case class Chess(
      name: String,
      description: String,
      turn: String,
      check: String
  )

  final case class TwentyQuestions(
      name: String,
      description: String,
      hint: String,
      hidden: String,
      reveal: String,
      hide: String,
      questionsLeft: String,
      askedOne: String,
      undo: String,
      outOfQuestions: String,
      newWord: String
  )

  final case class StoryBuilding(
      name: String,
      description: String,
      hint: String,
      howTitle: String,
      step1: String,
      step2: String,
      step3: String,
      variantsTitle: String,
      variantWord: String,
      variantSentence: String
  )

  final case class LastLetter(
      name: String,
      description: String,
      hint: String,
      newLetter: String
  )

  final case class MemoryChain(
      name: String,
      description: String,
      hint: String,
      newTheme: String
  )

  final case class ISpy(
      name: String,
      description: String,
      hint: String,
      howTitle: String,
      step1: String,
      step2: String,
      step3: String,
      tipsTitle: String,
      tip1: String,
      tip2: String
  )

  final case class WouldYouRather(
      name: String,
      description: String,
      hint: String,
      prefix: String,
      or: String,
      next: String
  )

  final case class Dice(
      name: String,
      description: String,
      roll: String,
      dice: String,
      sides: String,
      lastRolls: String,
      total: String
  )

  final case class SudokuVariant(name: String, description: String)

  final case class Sudoku(
      name: String,
      description: String,
      chooseVariant: String,
      changeVariant: String,
      newGame: String,
      undo: String,
      pencil: String,
      assist: String,
      emoji4: SudokuVariant,
      emoji6: SudokuVariant,
      easy: SudokuVariant,
      medium: SudokuVariant,
      hard: SudokuVariant
  )

  final case class JigsawVariant(name: String, description: String)

  final case class Jigsaw(
      name: String,
      description: String,
      instruction: String,
      newPicture: String,
      shuffle: String,
      peek: String,
      photo: String,
      won: String,
      easy: JigsawVariant,
      medium: JigsawVariant,
      hard: JigsawVariant
  )

  final case class WordBuilderLevel(name: String, description: String)

  final case class WordBuilder(
      name: String,
      description: String,
      easy: WordBuilderLevel,
      medium: WordBuilderLevel,
      hard: WordBuilderLevel,
      correct: String,
      nextWord: String,
      skip: String,
      printTitle: String,
      form: WordForm
  )

  final case class WordPageText(name: String, how: String)

  /** The Word Builder print sheet: form labels and page texts. */
  final case class WordForm(
      types: String,
      words: String,
      short: String,
      medium: String,
      long: String,
      caps: String,
      mix: String,
      newSheet: String,
      spell: WordPageText,
      missing: WordPageText,
      read: WordPageText,
      matchUp: WordPageText,
      secret: WordPageText,
      cross: WordPageText,
      draw: String
  )

  final case class MathPracticeLevel(name: String, description: String)

  final case class MathPractice(
      name: String,
      description: String,
      easy: MathPracticeLevel,
      medium: MathPracticeLevel,
      hard: MathPracticeLevel,
      howMany: String,
      pickGroup: String,
      correct: String,
      nextProblem: String,
      skip: String,
      printTitle: String,
      printHint: String,
      // Spoken-only words used to read a problem aloud (text-to-speech).
      plus: String,
      minus: String,
      equals: String,
      whatNumber: String,
      // Connector for a comparison, read as "{a} {compare} {b}?"
      // e.g. "8 is greater or less than 6?"
      compare: String,
      form: MathForm
  )

  /** The heading and the one-line instruction of a math puzzle page. */
  final case class MathPageText(name: String, how: String)

  /** The math print sheet: form labels and page texts. */
  final case class MathForm(
      types: String,
      numbers: String,
      crossing: String,
      pictures: String,
      upTo: String,
      start: String,
      newSheet: String,
      practice: MathPageText,
      word: MathPageText,
      pyramids: MathPageText,
      path: MathPageText,
      pathPictures: String,
      practicePictures: String,
      scales: MathPageText
  )

  final case class Clock(
      name: String,
      description: String,
      matchName: String,
      matchDesc: String,
      todName: String,
      todDesc: String,
      formatLabel: String,
      format12: String,
      format24: String,
      whatTime: String,
      pickClock: String,
      partOfDay: String,
      morning: String,
      afternoon: String,
      evening: String,
      night: String,
      correct: String,
      next: String,
      skip: String
  )

  final case class Reading(
      name: String,
      description: String,
      hint: String,
      search: String,
      freeEbook: String,
      bandTots: String,
      bandPicture: String,
      bandChapter: String,
      bandOlder: String
  )

  final case class MinesweeperVariant(name: String, description: String)

  final case class Minesweeper(
      name: String,
      description: String,
      chooseVariant: String,
      changeVariant: String,
      newGame: String,
      playing: String,
      youWon: String,
      youLost: String,
      revealMode: String,
      flagMode: String,
      easy: MinesweeperVariant,
      medium: MinesweeperVariant,
      hard: MinesweeperVariant
  )

  final case class MazeVariant(name: String, description: String)

  final case class Maze(
      name: String,
      description: String,
      instruction: String,
      won: String,
      clearPath: String,
      newGame: String,
      easy: MazeVariant,
      medium: MazeVariant,
      hard: MazeVariant
  )

  final case class DotToDot(
      name: String,
      description: String,
      instruction: String,
      won: String,
      newGame: String,
      form: DotForm
  )

  /** The labels of the Dot-to-Dot sheet form. */
  final case class DotForm(
      dots: String,
      upTo15: String,
      upTo30: String,
      upTo45: String,
      scene: String,
      themes: DotThemes,
      perPage: String,
      presetEasy: String,
      presetMedium: String,
      presetHard: String,
      newSheet: String
  )

  /** The names of the Dot-to-Dot scene themes. */
  final case class DotThemes(
      sea: String,
      farm: String,
      forest: String,
      jungle: String,
      space: String,
      garden: String,
      town: String,
      sky: String,
      winter: String,
      dinosaurs: String
  )

  final case class LetterTracing(
      name: String,
      description: String,
      instruction: String,
      previous: String,
      next: String,
      upper: String,
      lower: String,
      numbers: String,
      random: String,
      printTitle: String,
      form: TraceForm
  )

  /** The labels of the Letter Tracing sheet form. */
  final case class TraceForm(
      what: String,
      ownText: String,
      text: String,
      placeholder: String,
      pairs: String,
      pictureWords: String,
      guide: String,
      trace: String,
      fade: String,
      write: String,
      size: String,
      big: String,
      medium: String,
      small: String,
      cols2: String,
      random: String,
      presetEasy: String,
      presetMedium: String,
      presetHard: String,
      newSheet: String
  )

  final case class WordSearchVariant(name: String, description: String)

  final case class WordSearch(
      name: String,
      description: String,
      instruction: String,
      foundLabel: String,
      won: String,
      newGame: String,
      easy: WordSearchVariant,
      medium: WordSearchVariant,
      hard: WordSearchVariant
  )

  final case class GuideRobotVariant(name: String, description: String)

  final case class FreezeDance(
      name: String,
      description: String,
      instruction: String,
      start: String,
      stop: String,
      danceCue: String,
      freezeCue: String,
      srcSynth: String,
      srcSongs: String,
      synthHint: String,
      songsHint: String,
      pasteLabel: String,
      linkPlaceholder: String,
      linkLoad: String,
      linkInvalid: String,
      ytAdsNote: String,
      uploadLabel: String,
      uploadButton: String,
      freeMusicLabel: String,
      addOwn: String
  )

  final case class HotPotato(
      name: String,
      description: String,
      instruction: String,
      start: String,
      again: String,
      stop: String,
      passCue: String,
      caughtCue: String
  )

  /** One game's rules card inside the Active Games hub. `steps` and `tips` are
    * lists so each game can have however many it needs. */
  final case class ActiveGameRules(
      name: String,
      blurb: String,
      howTitle: String,
      steps: List[String],
      tipsTitle: String,
      tips: List[String]
  )

  final case class ActiveGames(
      name: String,
      description: String,
      lava: ActiveGameRules,
      tag: ActiveGameRules,
      hideSeek: ActiveGameRules,
      redLight: ActiveGameRules
  )

  final case class GuideRobot(
      name: String,
      description: String,
      instruction: String,
      instructionTurns: String,
      programLabel: String,
      emptyProgram: String,
      run: String,
      undo: String,
      clear: String,
      starHint: String,
      won: String,
      crashed: String,
      missed: String,
      missedStar: String,
      tryAgain: String,
      newGame: String,
      easy: GuideRobotVariant,
      medium: GuideRobotVariant,
      hard: GuideRobotVariant
  )

  final case class SeekAndFind(
      name: String,
      description: String,
      seekMode: String,
      seekModeDesc: String,
      countMode: String,
      countModeDesc: String,
      instruction: String,
      countInstruction: String,
      /** Counting question; `{}` is replaced by the emoji being counted. */
      howMany: String,
      won: String,
      countWon: String,
      newGame: String,
      easy: String,
      medium: String,
      hard: String
  )

  final case class Workbook(
      name: String,
      bannerTitle: String,
      bannerSubtitle: String,
      noBooksYet: String,
      createBook: String,
      unnamedBook: String,
      deleteBook: String,
      /** Delete confirmation; `{}` is replaced by the book's name. */
      deleteConfirmBody: String,
      replaceWithPreset: String,
      age45: String,
      age67: String,
      age8plus: String,
      travel: String,
      mathBoost: String,
      emptyPreset: String,
      coverPage: String,
      namePlaceholder: String,
      emojiLabel: String,
      printBook: String,
      /** Shown on the print button while the book's pages are generating. */
      printingBook: String,
      addPages: String,
      empty: String,
      previewLabel: String,
      fewer: String,
      more: String,
      paperName: String,
      paperBlank: String,
      paperLined: String,
      paperSquared: String,
      /** Three-line rows to learn to write: top line, dashed middle line,
        * baseline. Not the same name as the Letter Tracing activity. */
      paperHandwriting: String,
      /** The labels of the Paper form: the kind of paper and the size of
        * its lines or squares. */
      paperKind: String,
      paperSize: String,
      paperSmall: String,
      paperMedium: String,
      paperLarge: String,
      /** The home-screen Paper tool's blurb. */
      paperDescription: String,
      reorder: String,
      share: String,
      shareCopied: String,
      /** Shown when the clipboard is unreachable and the link is revealed for
        * manual copying instead. */
      shareManual: String,
      /** Standing banner when a save to local storage is refused. */
      saveFailed: String,
      exportBooks: String,
      importBooks: String,
      /** Flashed when an imported file isn't a readable workbook export. */
      importFailed: String
  )

  /** The print catalog: every kind of printable page, numbered. */
  final case class Catalog(
      title: String,
      intro: String,
      /** The title on the first printed page, for the child. */
      printTitle: String,
      printCatalog: String,
      /** The text of the print window of the catalog. */
      printCatalogText: String,
      open: String,
      addToWorkbook: String,
      newBook: String,
      openBook: String,
      /** The book bar and the add window: the current book of the catalog. */
      noBook: String,
      chooseBook: String,
      changeBook: String,
      /** The main button of the add window; `{}` is replaced by the book's
        * name. */
      addTo: String,
      /** The main button of the add window when there is no current book. */
      addToNewBook: String,
      /** The label of the bar button that opens the list of the book. */
      showBook: String,
      /** The badge of a card whose sheet is in the current book. */
      inBook: String,
      remove: String,
      /** The list of a book with no sheets. */
      bookEmpty: String,
      /** "6 sheets" (the rows of a book) and "11 pages", with the plural
        * form of the language. */
      sheetCount: Int => String,
      pageCount: Int => String,
      /** The text of the home tile. */
      homeDesc: String,
      countCircle: String,
      countWrite: String,
      /** The Dot-to-Dot kind: dots with numbers. */
      numbers: String,
      /** The filter chips: all pages, worksheets, pages to play with (game
        * material, also the heading of those pages). */
      filterAll: String,
      worksheets: String,
      toPlay: String
  )

  val en: Strings = Strings(
    drawAndGuess = DrawAndGuess(
      name = "Draw & Guess",
      description = "Draw the secret word and let the others guess it.",
      handoff = "Hand the device to the artist — only they get to peek!",
      showWord = "Show my word",
      yourWordIs = "Your secret word:",
      secretHint = "Don't say it — draw it!",
      startDrawing = "Start drawing",
      peek = "Peek",
      guessed = "They got it! 🎉",
      giveUp = "Show the word",
      theWordWas = "The word was:",
      nextRound = "Next artist"
    ),
    jigsaw = Jigsaw(
      name = "Jigsaw",
      description = "Fit the pieces together to rebuild the picture.",
      instruction = "Drag the pieces onto the board to finish the picture.",
      newPicture = "New picture",
      shuffle = "Shuffle",
      peek = "Peek",
      photo = "Your photo",
      won = "You did it! 🎉",
      easy = JigsawVariant("Easy", "9 pieces — a gentle start."),
      medium = JigsawVariant("Medium", "16 pieces — a real puzzle."),
      hard = JigsawVariant("Hard", "25 pieces — for patient builders.")
    ),
    freezeDance = FreezeDance(
      name = "Freeze Dance",
      description = "Dance to the music — and freeze when it stops!",
      instruction = "Press Start and dance. When the music stops, freeze! The last one still moving sits out the round.",
      start = "Start the music ▶",
      stop = "Stop",
      danceCue = "Dance! 🕺",
      freezeCue = "Freeze! 🧊",
      srcSynth = "Built-in",
      srcSongs = "Songs",
      synthHint = "A fresh, playful tune every time — no setup, works offline.",
      songsHint = "Tap a song to load it — or add your own below.",
      pasteLabel = "Or paste a link",
      linkPlaceholder = "YouTube or audio link…",
      linkLoad = "Load",
      linkInvalid = "Couldn't read that link. Try a YouTube link or a direct .mp3 link.",
      ytAdsNote = "Heads up: YouTube may show ads, which can interrupt the game.",
      uploadLabel = "Or use a file from this device",
      uploadButton = "Choose a song…",
      freeMusicLabel = "No file? Free music:",
      addOwn = "Use a link or file"
    ),
    hotPotato = HotPotato(
      name = "Hot Potato",
      description = "Pass it fast — don't get caught holding it when the music stops!",
      instruction = "Pass the potato — any small, soft object — around the circle while the music plays. It cuts out at a random moment, and whoever's holding it then is caught. Tap Play again for the next round.",
      start = "Start the music ▶",
      again = "Play again",
      stop = "Stop",
      passCue = "Pass it on! 🥔",
      caughtCue = "Caught! 💥"
    ),
    activeGames = ActiveGames(
      name = "Active Games",
      description = "Classic run-around games to play right now — no equipment, no setup.",
      lava = ActiveGameRules(
        name = "The Floor is Lava",
        blurb = "Whatever you do, stay off the floor.",
        howTitle = "How to play",
        steps = List(
          "Someone shouts \"the floor is lava!\" — from that second, touching the floor is forbidden.",
          "Everyone scrambles to get their feet off the ground: onto a sofa, a cushion, a chair.",
          "Anyone who touches the floor is out. The last one still safe wins the round."
        ),
        tipsTitle = "Make it your own",
        tips = List(
          "Agree first which furniture counts as safe and which is out of bounds.",
          "Scatter cushions as stepping stones and try to cross the whole room without touching down.",
          "Safety first: clear sharp corners and don't climb on anything that can tip over."
        )
      ),
      tag = ActiveGameRules(
        name = "Tag",
        blurb = "One player is \"it\" and chases the rest.",
        howTitle = "How to play",
        steps = List(
          "Pick who's \"it\" — a quick countdown or a chorus of \"not it!\" settles it.",
          "\"It\" chases everyone else and tries to tag a player with a touch.",
          "Whoever gets tagged is the new \"it\". Agree on the boundaries before you start."
        ),
        tipsTitle = "Fun variants",
        tips = List(
          "Freeze tag: a tagged player freezes until a free teammate crawls under their legs.",
          "Chain tag: everyone tagged joins hands with \"it\", and the chain keeps growing.",
          "Shadow tag: instead of touching, \"it\" stomps on your shadow — best in bright sun."
        )
      ),
      hideSeek = ActiveGameRules(
        name = "Hide and Seek",
        blurb = "One seeker counts while everyone hides.",
        howTitle = "How to play",
        steps = List(
          "One player is the seeker. They cover their eyes and count to twenty out loud.",
          "Everyone else scatters and hides while the counting goes on.",
          "\"Ready or not, here I come!\" — the seeker hunts until everyone is found."
        ),
        tipsTitle = "Fun variants",
        tips = List(
          "Sardines: one person hides and everyone seeks — when you find them, squeeze in and hide too.",
          "Agree where hiding is allowed, so nobody waits forever in a spot no one checks.",
          "Last one found becomes the next seeker."
        )
      ),
      redLight = ActiveGameRules(
        name = "Red Light, Green Light",
        blurb = "Creep forward — but freeze on red.",
        howTitle = "How to play",
        steps = List(
          "One player is the traffic light and stands at the far end with their back turned.",
          "On \"green light!\" everyone creeps forward; on \"red light!\" the light spins around.",
          "Anyone caught moving goes back to the start. First to tag the light wins and becomes it."
        ),
        tipsTitle = "Make it your own",
        tips = List(
          "The light can play with the timing — a long green, then a sudden red to catch sneaky feet.",
          "Try it in slow motion, or hopping on one leg, for extra giggles.",
          "Loads of space outdoors is best, but a long hallway works too."
        )
      )
    ),
    appTitle = "Tandu",
    tagline = "Your time together",
    common = Common(
      back = "Back",
      playAgain = "Play again",
      youWin = "You win!",
      draw = "It's a draw",
      player1 = "Player 1",
      player2 = "Player 2",
      confirm = "OK",
      close = "Close"
    ),
    home = Home(
      suggestActivity = "Suggest!",
      suggestAnother = "Suggest another",
      spinning = "Picking…",
      tools = "Tools",
      activities = "Activities",
      installApp = "Install app"
    ),
    sides = Sides(
      play = "Play",
      print = "Print",
      playDesc = "Games and things to do together",
      printDesc = "Worksheets and workbooks",
      alsoPrintable = "Also printable",
      alsoPlayable = "Also playable",
      switchLabel = "Play or print"
    ),
    filters = Filters(
      games = "Games",
      move = "Move",
      learn = "Learn",
      solo = "Solo",
      two = "Two",
      group = "3+",
      onTheGo = "On the go",
      favourites = "Favourites",
      addToFavourites = "Add to favourites",
      removeFromFavourites = "Remove from favourites",
      noFavouritesYet = "Tap the star on any activity to save it as a favourite.",
      searchPlaceholder = "Search activities…",
      noMatches = "No activities match your search.",
      hide = "Hide activity",
      unhide = "Show activity",
      showHidden = "Hidden"
    ),
    about = About(
      open = "About",
      title = "About Tandu",
      body = "Tandu is a little helper for picking something fun to do with the kids. Tap \"Suggest activity\" for a random idea, or browse the list. Some games are playable in the app, others are prompts for things you do offline — perfect for the car, the couch, or a rainy afternoon.",
      privacy = "Privacy policy"
    ),
    installHelp = InstallHelp(
      title = "Add Tandu to your Home Screen",
      body = "On iPhone or iPad, open this page in Safari (other browsers can't install it), tap the Share button at the bottom, then choose \"Add to Home Screen\". Tandu will then open like a normal app, full-screen and offline-ready."
    ),
    menu = Menu(
      open = "Menu",
      feedback = "Send feedback",
      language = "Language",
      readAloud = "Read aloud"
    ),
    mode = Mode(
      choose = "How do you want to play?",
      inApp = "Play in app",
      offline = "Play offline",
      lichess = "Play online",
      external = "Open online",
      p2p = "Play on two devices",
      experimentalBadge = "Experimental",
      experimentalWarning = "This mode is experimental and may not connect reliably."
    ),
    printable = Printable(
      print = "Print",
      blackAndWhite = "Black and white",
      blackAndWhiteHint = "Also for all other printing",
      level = "Level",
      changeSettings = "Change the settings",
      ownSettings = "Your own settings",
      pages = "Pages",
      custom = "Custom",
      answers = "Answers",
      enlarge = "Enlarge the preview",
      code = "Code",
      codeEdit = "Type the code from a printed page to print the same pages again",
      codeInvalid = "A code has 4 letters or digits, for example 7K2Q.",
      pageOf = (i, n) => s"Page $i of $n",
      howToPlay = "How to play",
      newPages = "New pages",
      bookCode = "Book code",
      bookCodeHint = "“New pages” gives the whole book new pages and one code, on the cover. To print the same pages again, type that code here."
    ),
    timer = Timer(
      name = "Timer",
      description = "Pick a duration and count down with a beep at the end",
      start = "Start",
      pause = "Pause",
      restart = "Restart"
    ),
    paint = Paint(
      name = "Paint",
      description = "Draw with your finger — pick a colour and go",
      clear = "Clear"
    ),
    offline = Offline(
      materials = Materials(
        paperPen = "paper + pen",
        printer = "printer",
        scissors = "scissors",
        laminatorOptional = "laminator (optional, for reuse)",
        deck52 = "standard 52-card deck",
        chessBoard = "chess board + pieces",
        checkersBoard = "checkers board + pieces",
        board = "a flat surface",
        none = "nothing — just imagination"
      ),
      battleships = BattleshipsOff(
        printTitle = "Battleships — boards for two players",
        ownLabel = "My fleet",
        enemyLabel = "Enemy waters",
        rules = Rules("How to play", List(
          "Draw your fleet in secret on the \"My fleet\" grid (skip this if the ships are already placed). Ships go across or down and may not touch, not even diagonally.",
          "Take turns calling shots by grid coordinates (letter + number). Mark hits with × and misses with · on the \"Enemy waters\" grid.",
          "After a hit, call \"hit\" — the opponent answers \"sunk\" once the whole ship is down.",
          "First player to sink the entire enemy fleet wins."
        )),
        modeAsk = "How do you want to play Battleships?",
        sheetRule = "Ships go across or down and never touch, not even at the corners. Take turns: call a square, for example B3.",
        form = BattleshipsForm("Board", "Ships", "Ships already placed", "placed", "New placement", "Easy", "Medium", "Hard")
      ),
      memory = MemoryOff(
        printTitle = "Memory — cut out the cards",
        cutHint = "Print the sheet, cut along the lines, shuffle face-down and play.",
        rules = Rules("How to play", List(
          "Shuffle the cards and lay them face-down in a grid.",
          "Take turns. Flip two cards: keep them if they match and go again; otherwise turn them back over.",
          "The player with the most pairs when the table is empty wins."
        )),
        form = MemoryForm("Pairs", "Back side", "New set", "Memory — card backs", "Print on both sides, flip on the long edge.")
      ),
      hangman = HangmanOff(
        keeperTitle = "Word for the keeper",
        keeperHint = "Hold the phone, peek at the word, then hide it. The others guess letters and you draw the gallows on paper.",
        reveal = "Show word",
        hide = "Hide word",
        tap = "Tap to reveal",
        categorySetting = "Category",
        categoryAny = "Any word",
        categoryAnimals = "Animals",
        categoryFoods = "Foods",
        categoryCountries = "Countries",
        drawHint = "Draw one body part of the hanged figure for each wrong letter.",
        rules = Rules("How to play", List(
          "One player thinks of a word (or the phone picks one) and draws blanks on paper — one blank per letter.",
          "The others guess letters one at a time. Correct letters go on the blanks; wrong letters are listed off to the side.",
          "Each wrong letter adds one body part to the gallows.",
          "Win by completing the word before the figure is whole; lose if the figure is finished first."
        )),
        gallowsTitle = "Drawing the gallows"
      ),
      chess = ChessOff(
        rules = Rules("How to play", List(
          "Two players. White moves first; players alternate one move per turn.",
          "Capture the opposing king (checkmate) to win.",
          "A king under attack is \"in check\" — you must get out of check on the next move.",
          "If you have no legal moves and you're not in check, the game is a draw (stalemate)."
        )),
        pieces = Rules("How the pieces move", List(
          "Pawn: forward one square; two from its starting square. Captures diagonally one square.",
          "Knight: L-shape — two then one, jumps over other pieces.",
          "Bishop: any number of squares diagonally.",
          "Rook: any number of squares in a straight line (horizontal or vertical).",
          "Queen: any number of squares in any direction.",
          "King: one square in any direction."
        )),
        specials = Rules("Special moves", List(
          "Castling: king moves two squares toward a rook, the rook hops over to the other side. Allowed if neither piece has moved, no pieces are between them, and the king isn't crossing through check.",
          "En passant: a pawn that has just moved two squares can be captured by an adjacent enemy pawn — but only on the very next move.",
          "Promotion: a pawn that reaches the far rank becomes a queen (or rook/bishop/knight, your choice)."
        )),
        printTitle = "Chess — how the pieces move",
        lichessLabel = "Open Lichess"
      ),
      ticTacToe = TicTacToeOff(
        rules = Rules("How to play", List(
          "Draw a 3×3 grid on paper.",
          "Take turns marking X or O in empty squares.",
          "First to get three in a row — horizontal, vertical, or diagonal — wins."
        )),
        gomokuTipTitle = "Mastered it?",
        gomokuTip = "Try gomoku next: a bigger grid, get five in a row. Same idea, much more interesting."
      ),
      fourInARow = FourInARowOff(
        rules = Rules("How to play", List(
          "Use a printed board, or draw a grid 7 squares wide and 6 tall.",
          "Take turns choosing a column. Your mark (X or O) goes in the lowest empty space of that column — as if it fell to the bottom.",
          "First to get four in a row — horizontal, vertical, or diagonal — wins.",
          "If the grid fills up with no four in a row, it's a draw."
        ))
      ),
      solitaire = SolitaireOff(
        rules = Rules("Klondike — how to play", List(
          "Deal seven tableau columns: 1, 2, 3, 4, 5, 6, 7 cards. Top card of each column face-up.",
          "Remaining cards form the stock — flip one (or three) onto the waste pile.",
          "Build the tableau down in alternating colors. Move sequences as a unit. An empty column accepts a king.",
          "Build the foundations up by suit, Ace to King. Win when all four foundations are complete."
        )),
        setupExample = "Initial setup"
      ),
      categories = CategoriesOff(
        printTitle = "Categories — score sheet",
        categoriesLabel = "Category",
        scoresLabel = "Score",
        totalLabel = "Total",
        curatedNote = "One letter per column. Fill in a word for every category that starts with that letter.",
        rules = Rules("How to play", List(
          "Each round, tap New round below for a letter. Everyone writes it at the top of the next empty column.",
          "Set a timer (about three minutes). Everyone tries to write one word per category that starts with that letter.",
          "When time's up, compare answers: one point per unique answer; if two players wrote the same word, neither scores.",
          "Play all the columns. Add up the scores in the Total row; the highest total wins."
        )),
        form = CategoriesForm("Categories", "Basic", "Mixed", "Rounds", "New set")
      ),
      checkers = CheckersOff(
        rules = Rules("How to play", List(
          "Each player has 12 pieces on the dark squares of the back three rows.",
          "Move diagonally forward to an empty dark square. Capture by jumping over an adjacent enemy onto the empty square beyond.",
          "If a capture is available you must take it; multi-jumps continue in one turn.",
          "Reach the back row and your piece is \"crowned\" — a king can move and capture both forward and backward.",
          "Win by capturing all enemy pieces or blocking them so they can't move."
        )),
        lichessLabel = "Open lidraughts"
      ),
      sudoku = SudokuOff(
        printTitle = "Sudoku",
        sheetHint = "Print the sheet, grab a pen, and solve. Turn on Answers to add the solutions at the end.",
        form = SudokuForm(
          size = "Size",
          symbols = "Symbols",
          symbolsShapes = "Shapes",
          symbolsDigits = "Digits",
          level = "Difficulty",
          perPage = "Puzzles per page"
        ),
        rules = Rules("How to play", List(
          "Fill the grid so every row, every column, and every 3×3 box contains each digit 1–9 exactly once.",
          "The given numbers can't change. Use small pencil marks for candidates when you're unsure.",
          "Work by elimination: if a cell can only hold one digit, that's the answer."
        ))
      ),
      maze = MazeOff(
        printTitle = "Mazes — help the mouse find the cheese",
        sheetHint = "Print the sheet and draw a path from the mouse to the cheese with a pencil. There's one way through each maze.",
        form = MazeForm(
          size = "Size",
          loops = "Loops",
          loopsOff = "None",
          loopsFew = "A few",
          loopsMany = "Many",
          perPage = "Mazes per page",
          style = "Style",
          styleWinding = "Winding",
          styleBalanced = "Balanced",
          styleBranchy = "Branchy",
          shapes = "Shapes",
          shapeAll = "All",
          shapeSquare = "Square",
          shapeCircle = "Circle",
          shapeHex = "Hex"
        ),
        rules = Rules("How to play", List(
          "Start at the mouse 🐭 and find a path to the cheese 🧀.",
          "You can't cross the walls — only follow the open corridors.",
          "Stuck in a dead-end? Back up and try another turn."
        ))
      ),
      dotToDot = DotToDotOff(
        printTitle = "Dot to Dot — connect the numbers",
        sheetHint = "Print the sheet and connect the dots with a pencil, starting at 1. Join the last dot back to 1 to finish the picture.",
        rules = Rules("How to play", List(
          "Find dot number 1 and draw a line to dot 2, then 3, and so on.",
          "When you reach the last dot, connect it back to dot 1.",
          "A picture appears — colour it in if you like!"
        ))
      ),
      wordSearch = WordSearchOff(
        printTitle = "Word Search — find the hidden words",
        sheetHint = "Print the sheet and circle each word you find. The word list sits below the grid.",
        wordsLabel = "Find these words",
        form = WordSearchForm(
          perPage = "Puzzles per page",
          size = "Size",
          words = "Words",
          directions = "Directions",
          diagonal = "Diagonal",
          backwards = "Backwards"
        ),
        rules = Rules("How to play", List(
          "Every word from the list is hidden in the grid of letters.",
          "Words run in a straight line — across, down, or diagonally, sometimes backwards.",
          "Circle each word as you find it and cross it off the list."
        ))
      ),
      guideRobot = GuideRobotOff(
        printTitle = "Guide the Robot",
        sheetHint = "Print the sheet. Write the commands that drive each robot to its flag, or follow a program and mark where the robot stops.",
        writeLabel = "Write the program",
        form = GuideRobotForm(
          tasks = "Tasks",
          taskWrite = "Write the program",
          taskStop = "Where does it stop?",
          perPage = "Boards per page",
          size = "Size",
          commands = "Commands",
          arrows = "Arrows",
          turns = "Turns",
          walls = "Walls",
          star = "Collect a ⭐ first",
          length = "Program length",
          keyForward = "forward",
          keyLeft = "turn left",
          keyRight = "turn right",
          stopLabel = "Mark where the robot stops"
        ),
        rules = Rules("How to play", List(
          "The robot 🤖 starts on the grid. Each board shows which commands to use.",
          "Arrows (↑ ↓ ← →): one square per arrow.",
          "Turns: ↑ forward, ↺ turn left, ↻ turn right. The small arrow shows where the robot faces.",
          "Write the program: drive the robot to the flag 🏁, over the star ⭐ first if there is one. Walls 🧱 block the way.",
          "Where does it stop? Follow the printed program and mark the square where the robot stops."
        ))
      ),
      seekAndFind = SeekAndFindOff(
        printTitle = "Seek & Find — find and circle",
        countPrintTitle = "Seek & Find — count and circle",
        sheetHint = "Print a sheet and circle every picture from the list — or count them and circle the right numbers.",
        findLabel = "Find and circle:",
        countLabel = "Count each picture and circle the right number:",
        countSheetName = "Counting",
        form = SeekAndFindForm(
          task = "Task",
          taskFind = "Find and circle",
          taskCount = "Count",
          theme = "Theme",
          themeAll = "All",
          kinds = "Kinds of pictures",
          perKind = "How many of each",
          extras = "Other pictures",
          layout = "Layout",
          tidy = "Tidy",
          mixed = "Mixed",
          wild = "Wild",
          lookAlikes = "Look-alike pictures",
          showCounts = "Show how many to find",
          answer = "Answer",
          answerCircle = "Circle a number",
          answerWrite = "Write the number",
          countWriteTitle = "Seek & Find — count and write",
          countWriteLabel = "Count each picture and write the number in its box:"
        ),
        rules = Rules("How to play", List(
          "Look at the list at the top of the sheet.",
          "Find every matching picture in the big scene and circle it.",
          "On the counting sheet, count each kind of picture and circle the right number next to it."
        ))
      )
    ),
    ticTacToe = TicTacToe(
      name = "Tic-tac-toe",
      description = "Classic 3-in-a-row or Gomoku 5-in-a-row.",
      turn = "Turn",
      wins = "wins!",
      chooseVariant = "Choose game",
      changeVariant = "Change game",
      classic = TttVariant("Classic", "3×3 board, get 3 in a row. Quick and simple."),
      gomoku = TttVariant("Gomoku", "10×10 board, get 5 in a row. Harder strategy."),
      form = TttForm("Game", "Tic-tac-toe (3×3)", "Gomoku (five in a row)", "Boards per page", "Board", counted("board", "boards"))
    ),
    rollAndDraw = RollAndDraw(
      name = "Roll and draw",
      theme = "Theme",
      roll = "Roll",
      note = "Roll the die once for each row and draw the part with the same number. Then roll again for the next row!",
      newChart = "New charts",
      rows = RollRows("Body", "Eyes", "Mouth", "Arms", "Legs", "On top"),
      monster = RollTheme("Monster", "Roll a monster", "Draw your monster here", "My monster is called"),
      robot = RollTheme("Robot", "Roll a robot", "Draw your robot here", "My robot is called"),
      alien = RollTheme("Alien", "Roll an alien", "Draw your alien here", "My alien is called"),
      rules = Rules("How to play", List(
        "You need a die, a pencil and crayons. Each child gets a sheet.",
        "Roll the die for the first row, the body. Find the column with the same number of dots and draw that body in the big frame.",
        "Roll again for each next row and add that part to your drawing.",
        "The dashed grey shapes only show where a part joins the body. Do not draw them.",
        "At the end, colour your creature and give it a name."
      ))
    ),
    dotsAndBoxes = DotsAndBoxes(
      name = "Dots and boxes",
      note = "Take turns to join two dots next to each other. Close a box: write your initial in it and go again. Most boxes wins.",
      rules = Rules("How to play", List(
        "You need a pen each (two colours help). 2 players.",
        "Take turns to draw one line between two dots next to each other, across or down (not slanted).",
        "If your line closes the fourth side of a box, write your initial in the box and draw one more line.",
        "When all boxes are closed, count them. The player with more boxes wins."
      ))
    ),
    paperSoccer = PaperSoccer(
      name = "Paper soccer",
      field = "Field",
      note = "Draw one line to a next dot (slanted too). Never on a line or along the wall. Ball on a used dot or the wall: move again. Score in the other goal. Can't move: you lose.",
      rules = Rules("How to play", List(
        "The ball starts on the big dot. Move it one dot on, in any of the 8 directions.",
        "Never draw on a line that is already there, or along the wall.",
        "If the ball stops on a dot that already has a line, or on the wall, move again.",
        "Score in the other player's goal. If you cannot move, you lose."
      ))
    ),
    fourInARow = FourInARow(
      name = "Four in a Row",
      description = "Drop discs and line up four before your opponent does.",
      turn = "Turn",
      wins = "wins!",
      chooseOpponent = "Who are you playing?",
      changeOpponent = "Change opponent",
      friend = TttVariant("Two players", "Take turns on one device."),
      computer = TttVariant("Vs computer", "Play solo against the computer."),
      you = "You",
      thinking = "Computer is thinking…",
      computerWins = "Computer wins!"
    ),
    battleships = Battleships(
      name = "Battleships",
      description = "Sink the other player's fleet on a 10×10 grid.",
      yourTurn = "Your turn",
      fireAt = "Tap a cell on the enemy board to fire.",
      hit = "Hit!",
      miss = "Miss.",
      sunk = "Ship sunk!",
      allSunk = "Fleet destroyed!",
      showMyBoard = "Show my board",
      hideMyBoard = "Hide my board",
      enemyBoard = "Enemy waters",
      endTurn = "End turn",
      p2p = BattleshipsP2P(
        title = "Two-device play",
        intro = "Connect two phones to play with hidden boards. One device creates a game, the other joins with the same code.",
        create = "Create game",
        join = "Join game",
        connect = "Connect",
        shareCode = "Share this code with the other device",
        enterCode = "Enter the code from the other device",
        waiting = "Waiting for the other device…",
        yourTurn = "Your turn",
        opponentTurn = "Opponent's turn",
        waitingShot = "Waiting for their shot…",
        waitingResolve = "Waiting for the result…",
        youWin = "You win!",
        youLose = "You lose."
      )
    ),
    wordAssociation = WordAssociation(
      name = "Word association",
      description = "Say the first word that pops into your head.",
      hint = "Take turns. Each player says the first word the previous one brings to mind.",
      nextWord = "New word"
    ),
    categoriesGame = Categories(
      name = "Categories",
      description = "Name things in a category, all starting with a given letter.",
      hint = "Take turns. Whoever stalls or repeats loses the round.",
      next = "New round",
      startingWith = "starting with letter"
    ),
    solitaire = Solitaire(
      name = "Solitaire",
      description = "The classic one-player card game.",
      undo = "Undo",
      newGame = "New game"
    ),
    memory = Memory(
      name = "Memory",
      description = "Find the matching pairs. Take turns.",
      turn = "Turn",
      wins = "wins!",
      chooseVariant = "Choose size",
      changeVariant = "Change size",
      easy = MemoryVariant("Easy", "6 pairs — quick warm-up."),
      medium = MemoryVariant("Medium", "8 pairs — a real game."),
      hard = MemoryVariant("Hard", "12 pairs — for sharp eyes.")
    ),
    hangman = Hangman(
      name = "Hangman",
      description = "Guess the word, letter by letter.",
      livesLeft = "Lives left:",
      newWord = "New word",
      youWon = "You got it!",
      youLost = "Out of guesses."
    ),
    checkers = Checkers(
      name = "Checkers",
      description = "Capture all the other player's pieces, or block them in.",
      turn = "Turn"
    ),
    chess = Chess(
      name = "Chess",
      description = "The classic strategy game.",
      turn = "Turn",
      check = "Check!"
    ),
    twentyQuestions = TwentyQuestions(
      name = "20 questions",
      description = "One player thinks of a thing. The others have 20 yes/no questions to guess it.",
      hint = "Keeper: tap reveal to peek at the word, then hide it. Tap \"Asked!\" each time a question is asked.",
      hidden = "🤫 hidden",
      reveal = "Reveal",
      hide = "Hide",
      questionsLeft = "Questions left:",
      askedOne = "Asked!",
      undo = "−1",
      outOfQuestions = "Out of questions! Last guess wins or loses.",
      newWord = "New word"
    ),
    storyBuilding = StoryBuilding(
      name = "Story building",
      description = "Make up a story together, one piece at a time.",
      hint = "No app help — just rules. Take turns and see where the story goes.",
      howTitle = "How to play",
      step1 = "Someone starts with one piece — a word or a sentence.",
      step2 = "Going around, each person adds one more piece that continues the story.",
      step3 = "Try to keep it making sense. Laugh when it doesn't.",
      variantsTitle = "Choose a granularity",
      variantWord = "One word each — quick, chaotic, great for short bursts.",
      variantSentence = "One sentence each — slower, builds a longer story."
    ),
    lastLetter = LastLetter(
      name = "Last letter",
      description = "Each word starts with the last letter of the previous one.",
      hint = "Take turns. Say a word that starts with the last letter of the word before. No repeats.",
      newLetter = "New letter"
    ),
    wouldYouRather = WouldYouRather(
      name = "Would you rather",
      description = "Pick between two silly options — and say why.",
      hint = "Read both. Everyone picks one and explains why. No wrong answers.",
      prefix = "Would you rather...",
      or = "or",
      next = "New dilemma"
    ),
    dice = Dice(
      name = "Virtual dice",
      description = "Roll dice when you've lost the real ones",
      roll = "Roll",
      dice = "Dice",
      sides = "Sides",
      lastRolls = "Last rolls",
      total = "Total"
    ),
    sudoku = Sudoku(
      name = "Sudoku",
      description = "Fill the 9×9 grid so every row, column and box has 1–9.",
      chooseVariant = "Choose difficulty",
      changeVariant = "Change difficulty",
      newGame = "New game",
      undo = "Undo",
      pencil = "Pencil",
      assist = "Helper",
      emoji4 = SudokuVariant("Pictures 4×4", "Four pictures — perfect for little solvers."),
      emoji6 = SudokuVariant("Pictures 6×6", "Six pictures — one step up."),
      easy = SudokuVariant("Easy", "More clues — a friendly start."),
      medium = SudokuVariant("Medium", "Fewer clues — a real challenge."),
      hard = SudokuVariant("Hard", "Sparse clues — for sharp solvers.")
    ),
    minesweeper = Minesweeper(
      name = "Minesweeper",
      description = "Clear the board without stepping on a mine.",
      chooseVariant = "Choose size",
      changeVariant = "Change size",
      newGame = "New game",
      playing = "Watch your step…",
      youWon = "Cleared!",
      youLost = "Boom!",
      revealMode = "Reveal",
      flagMode = "Flag",
      easy = MinesweeperVariant("Easy", "9×9 with 10 mines."),
      medium = MinesweeperVariant("Medium", "12×12 with 25 mines."),
      hard = MinesweeperVariant("Hard", "16×12 with 40 mines.")
    ),
    dotToDot = DotToDot(
      name = "Dot to Dot",
      description = "Connect the numbered dots to reveal a picture.",
      instruction = "Tap the dots in order, starting at 1 — watch the picture appear.",
      won = "You revealed the picture! ✨",
      newGame = "New picture",
      form = DotForm(
        dots = "Dots",
        upTo15 = "Up to 15",
        upTo30 = "Up to 30",
        upTo45 = "Up to 45",
        scene = "Scene",
        themes = DotThemes(
          sea = "Under the sea",
          farm = "On the farm",
          forest = "In the forest",
          jungle = "In the jungle",
          space = "In space",
          garden = "In the garden",
          town = "In town",
          sky = "In the sky",
          winter = "Winter",
          dinosaurs = "Dinosaurs"
        ),
        perPage = "Puzzles per page",
        presetEasy = "Easy",
        presetMedium = "Medium",
        presetHard = "Hard",
        newSheet = "New sheet"
      )
    ),
    letterTracing = LetterTracing(
      name = "Handwriting",
      description = "Trace letters and numbers.",
      instruction = "Trace the gray shape with your finger.",
      previous = "Previous",
      next = "Next",
      upper = "Big letters",
      lower = "Small letters",
      numbers = "Numbers",
      random = "Random",
      printTitle = "Handwriting — worksheet",
      form = TraceForm(
        what = "What to trace",
        ownText = "Own text",
        text = "Text",
        placeholder = "e.g. A-, m-p, Ola",
        pairs = "Pairs (Aa)",
        pictureWords = "Picture words",
        guide = "Guide",
        trace = "Trace",
        fade = "Fade",
        write = "Write",
        size = "Size",
        big = "Big",
        medium = "Medium",
        small = "Small",
        cols2 = "2 columns",
        random = "Random order",
        presetEasy = "Easy",
        presetMedium = "Medium",
        presetHard = "Hard",
        newSheet = "New sheet"
      )
    ),
    seekAndFind = SeekAndFind(
      name = "Seek & Find",
      description = "Spot the hidden pictures in a busy scene.",
      seekMode = "Find them all",
      seekModeDesc = "Tap every picture from the list.",
      countMode = "How many?",
      countModeDesc = "Count the pictures and pick the number.",
      instruction = "Find and tap every picture from the list above.",
      countInstruction = "Count carefully, then tap the right number.",
      howMany = "How many {}?",
      won = "You found them all! 👀",
      countWon = "That's right! 🎉",
      newGame = "New scene",
      easy = "Easy",
      medium = "Medium",
      hard = "Hard"
    ),
    maze = Maze(
      name = "Maze",
      description = "Help the mouse find the cheese.",
      instruction = "Swipe or drag to guide the mouse to the cheese — arrow keys work too.",
      won = "You found the cheese! 🧀",
      clearPath = "Clear path",
      newGame = "New maze",
      easy = MazeVariant("Easy", "10×10 with gentle loops."),
      medium = MazeVariant("Medium", "16×16, one way through."),
      hard = MazeVariant("Hard", "24×24, a real labyrinth.")
    ),
    wordSearch = WordSearch(
      name = "Word Search",
      description = "Find the hidden words in the grid.",
      instruction = "Drag across the letters to trace a word — across, down, or diagonally.",
      foundLabel = "Found",
      won = "You found them all! 🔍",
      newGame = "New puzzle",
      easy = WordSearchVariant("Easy", "8×8, 6 words, across and down."),
      medium = WordSearchVariant("Medium", "11×11, 8 words, with diagonals."),
      hard = WordSearchVariant("Hard", "13×13, 10 words, every direction.")
    ),
    guideRobot = GuideRobot(
      name = "Guide the Robot",
      description = "Program the arrows to drive the robot home.",
      instruction = "Tap the arrows to build a path, then press Run to send the robot off.",
      instructionTurns = "Tap forward and the turn buttons to steer the robot, then press Run.",
      programLabel = "Your program",
      emptyProgram = "Tap the arrows below to add steps.",
      run = "Run ▶",
      undo = "Undo",
      clear = "Clear",
      starHint = "Drive over the star ⭐ before reaching the flag 🏁.",
      won = "The robot made it! 🤖",
      crashed = "Bonk! The robot hit a wall. Try again.",
      missed = "The robot didn't reach the flag. Try again.",
      missedStar = "Grab the star ⭐ first! Try again.",
      tryAgain = "Try again",
      newGame = "New puzzle",
      easy = GuideRobotVariant("Easy", "5×5, a clear path to the flag."),
      medium = GuideRobotVariant("Medium", "6×6 with walls to steer around."),
      hard = GuideRobotVariant("Hard", "6×6 — grab the star, then the flag.")
    ),
    wordBuilder = WordBuilder(
      name = "Read & Spell",
      description = "Spell words and pick matching pictures.",
      easy = WordBuilderLevel("Easy", "Short words, no extra letters."),
      medium = WordBuilderLevel("Medium", "Longer words, a few extra letters."),
      hard = WordBuilderLevel("Hard", "Long words with extra letters."),
      correct = "Well done!",
      nextWord = "Next word",
      skip = "Skip",
      printTitle = "Read & Spell — worksheet",
      form = WordForm(
        types = "Page types",
        words = "Words",
        short = "Short",
        medium = "Medium",
        long = "Long",
        caps = "Capitals",
        mix = "Mix types on a page",
        newSheet = "New words",
        spell = WordPageText("Spell it", "Use the letters to write the word for the picture."),
        missing = WordPageText("Missing letters", "Write the missing letters. The letters you need are under each word."),
        read = WordPageText("Read and circle", "Read the word. Circle its picture."),
        matchUp = WordPageText("Match", "Draw a line from each word to its picture."),
        secret = WordPageText("Secret word", "Write the first letter of each picture. Draw the word you get."),
        cross = WordPageText("Picture crossword", "Write the word for each picture in the grid. → across, ↓ down."),
        draw = "draw it"
      )
    ),
    mathPractice = MathPractice(
      name = "Math Practice",
      description = "Count, compare, add and subtract.",
      easy   = MathPracticeLevel("Easy",   "Count and compare with pictures, up to 10."),
      medium = MathPracticeLevel("Medium", "Add and subtract within 10."),
      hard   = MathPracticeLevel("Hard",   "Add and subtract within 20, with missing numbers."),
      howMany = "How many?",
      pickGroup = "Pick the matching group",
      correct = "Well done!",
      nextProblem = "Next",
      skip = "Skip",
      printTitle = "Math Practice — worksheet",
      printHint = "Pick the page types and the numbers, then print.",
      plus = "plus",
      minus = "minus",
      equals = "equals",
      whatNumber = "what number",
      compare = "is greater or less than",
      form = MathForm(
        types = "Page types",
        numbers = "Numbers up to",
        crossing = "Crossing ten",
        pictures = "Pictures",
        upTo = "Up to",
        start = "START",
        newSheet = "New puzzles",
        practice = MathPageText("Practice rows", "Write the answers."),
        word = MathPageText("Secret word", "Solve each sum. Find the answer in the key and write its letter in the box."),
        pyramids = MathPageText("Number pyramids", "Each brick is the sum of the two bricks under it. Fill in the empty bricks."),
        path = MathPageText("Math maze", "Draw a line from START to the flag. You may pass a gate only when its sum makes the number in the circle."),
        pathPictures = "Draw a line from START to the flag. You may pass a gate only when it holds as many things as the number in the circle.",
        practicePictures = "Count and write the answers. For a minus, first cross out that many things.",
        scales = MathPageText("Balance scales", "Both sides weigh the same. Write the missing weight.")
      )
    ),
    clock = Clock(
      name = "Clock",
      description = "Tell the time on a clock.",
      matchName = "Read the clock",
      matchDesc = "Match analog and digital, to the quarter hour.",
      todName = "Part of the day",
      todDesc = "Name the part of the day from the time.",
      formatLabel = "Clock",
      format12 = "12-hour",
      format24 = "24-hour",
      whatTime = "What time is it?",
      pickClock = "Pick the matching clock",
      partOfDay = "What part of the day?",
      morning = "Morning",
      afternoon = "Afternoon",
      evening = "Evening",
      night = "Night",
      correct = "Well done!",
      next = "Next",
      skip = "Skip"
    ),
    reading = Reading(
      name = "Reading",
      description = "Read a classic together.",
      hint = "Below you can find some inspirations.",
      search = "Search",
      freeEbook = "E-book",
      bandTots = "Ages 0–3",
      bandPicture = "Ages 3–6",
      bandChapter = "Ages 5–9",
      bandOlder = "Ages 8+"
    ),
    memoryChain = MemoryChain(
      name = "Memory train",
      description = "Repeat the whole list, then add one more.",
      hint = "Take turns. Each player repeats everything said so far, in order, then adds one new thing. Break the chain and you're out.",
      newTheme = "New theme"
    ),
    iSpy = ISpy(
      name = "I Spy",
      description = "Spot something nearby and give one clue.",
      hint = "A looking game — best with things you can all see right now.",
      howTitle = "How to play",
      step1 = "One player secretly picks something everyone can see.",
      step2 = "They give one clue, like \"I spy something red\".",
      step3 = "The others guess out loud. First to get it picks the next thing.",
      tipsTitle = "Clue ideas",
      tip1 = "By colour, shape, size or what it's made of.",
      tip2 = "Or by first letter: \"…something beginning with B\"."
    ),
    workbook = Workbook(
      name = "Workbook",
      bannerTitle = "Print a workbook",
      bannerSubtitle = "A fresh activity book every time — pick, print, play.",
      noBooksYet = "No books yet. Create one — a fresh activity book in a few taps.",
      createBook = "Create a book",
      unnamedBook = "Untitled",
      deleteBook = "Delete this book",
      deleteConfirmBody = "Delete “{}”? This can't be undone.",
      replaceWithPreset = "Replace with a preset",
      age45 = "Ages 4–5",
      age67 = "Ages 6–7",
      age8plus = "Ages 8+",
      travel = "Travel pack",
      mathBoost = "Math boost",
      emptyPreset = "Empty",
      coverPage = "Cover page",
      namePlaceholder = "Book name",
      emojiLabel = "Book picture",
      printBook = "Print the book",
      printingBook = "Preparing…",
      addPages = "Add pages",
      empty = "Pick a preset or add pages to fill the book.",
      previewLabel = "Preview",
      fewer = "Fewer",
      more = "More",
      paperName = "Paper",
      paperBlank = "Blank",
      paperLined = "Lined",
      paperSquared = "Squared",
      paperHandwriting = "Writing lines",
      paperKind = "Kind",
      paperSize = "Size",
      paperSmall = "Small",
      paperMedium = "Medium",
      paperLarge = "Large",
      paperDescription = "Blank, lined, squared and writing-line sheets to print.",
      reorder = "Reorder",
      share = "Share",
      shareCopied = "Link copied!",
      shareManual = "Couldn't copy automatically — copy this link:",
      saveFailed = "Couldn't save — your browser storage may be full or blocked. Recent changes might not be kept.",
      exportBooks = "Export all",
      importBooks = "Import",
      importFailed = "That file isn't a workbook export."
    ),
    catalog = Catalog(
      title = "Print catalog",
      intro = "Everything Tandu can print. Tap a page to open it.",
      printTitle = "What would you like to print?",
      printCatalog = "Print the catalog",
      printCatalogText = "All example pages, 9 on each A4 sheet, each with its number. Choose with your child on paper, then find the number here.",
      open = "Open",
      addToWorkbook = "Add to workbook",
      newBook = "New book",
      openBook = "Open the book",
      noBook = "No book yet",
      chooseBook = "Choose a book",
      changeBook = "Change book",
      addTo = "Add to “{}”",
      addToNewBook = "Add to a new book",
      showBook = "Show the sheets in the book",
      inBook = "in book",
      remove = "Remove",
      bookEmpty = "This book has no sheets yet. Open a page of the catalog and add it to the book.",
      sheetCount = counted("sheet", "sheets"),
      pageCount = counted("page", "pages"),
      homeDesc = "Every sheet you can print, on one page — let your child pick.",
      countCircle = "Count and circle",
      countWrite = "Count and write",
      numbers = "Numbers",
      filterAll = "All",
      worksheets = "Worksheets",
      toPlay = "To play with"
    )
  )

  val pl: Strings = Strings(
    drawAndGuess = DrawAndGuess(
      name = "Kalambury",
      description = "Narysuj tajne słowo, a reszta niech zgaduje.",
      handoff = "Podaj urządzenie osobie rysującej — tylko ona może podejrzeć!",
      showWord = "Pokaż moje słowo",
      yourWordIs = "Twoje tajne słowo:",
      secretHint = "Nie mów — narysuj!",
      startDrawing = "Zacznij rysować",
      peek = "Podejrzyj",
      guessed = "Zgadli! 🎉",
      giveUp = "Pokaż słowo",
      theWordWas = "To było słowo:",
      nextRound = "Następny artysta"
    ),
    jigsaw = Jigsaw(
      name = "Puzzle",
      description = "Złóż obrazek z kawałków.",
      instruction = "Przeciągaj kawałki na planszę, aby ułożyć obrazek.",
      newPicture = "Nowy obrazek",
      shuffle = "Wymieszaj",
      peek = "Podejrzyj",
      photo = "Twoje zdjęcie",
      won = "Udało się! 🎉",
      easy = JigsawVariant("Łatwe", "9 kawałków — łagodny start."),
      medium = JigsawVariant("Średnie", "16 kawałków — prawdziwa układanka."),
      hard = JigsawVariant("Trudne", "25 kawałków — dla cierpliwych.")
    ),
    freezeDance = FreezeDance(
      name = "Tańcz i zastygnij",
      description = "Tańcz do muzyki — i zastygnij w bezruchu, gdy ucichnie!",
      instruction = "Naciśnij Start i tańcz. Gdy muzyka cichnie — zastygnij w bezruchu! Kto poruszy się ostatni, pauzuje rundę.",
      start = "Włącz muzykę ▶",
      stop = "Stop",
      danceCue = "Tańcz! 🕺",
      freezeCue = "Zastygnij! 🧊",
      srcSynth = "Wbudowana",
      srcSongs = "Piosenki",
      synthHint = "Za każdym razem nowa, wesoła melodia — bez konfiguracji, działa offline.",
      songsHint = "Dotknij piosenki, aby ją wczytać — lub dodaj własną poniżej.",
      pasteLabel = "Albo wklej link",
      linkPlaceholder = "Link do YouTube lub audio…",
      linkLoad = "Wczytaj",
      linkInvalid = "Nie udało się odczytać linku. Spróbuj linku z YouTube lub bezpośredniego linku .mp3.",
      ytAdsNote = "Uwaga: YouTube może wyświetlać reklamy, które przerwą zabawę.",
      uploadLabel = "Albo użyj pliku z tego urządzenia",
      uploadButton = "Wybierz utwór…",
      freeMusicLabel = "Brak pliku? Darmowa muzyka:",
      addOwn = "Użyj linku lub pliku"
    ),
    hotPotato = HotPotato(
      name = "Gorący ziemniak",
      description = "Podawaj szybko — nie daj się złapać z nim w rękach, gdy muzyka ucichnie!",
      instruction = "Podawajcie ziemniaka — dowolny mały, miękki przedmiot — w kółko, gdy gra muzyka. Urwie się w losowym momencie, a kto go wtedy trzyma, ten złapany. Naciśnij „Zagraj jeszcze raz”, by zacząć kolejną rundę.",
      start = "Włącz muzykę ▶",
      again = "Zagraj jeszcze raz",
      stop = "Stop",
      passCue = "Podawaj dalej! 🥔",
      caughtCue = "Złapany! 💥"
    ),
    activeGames = ActiveGames(
      name = "Gry ruchowe",
      description = "Klasyczne gry do biegania od ręki — bez sprzętu, bez przygotowań.",
      lava = ActiveGameRules(
        name = "Podłoga to lawa",
        blurb = "Cokolwiek robisz, nie dotykaj podłogi.",
        howTitle = "Jak grać",
        steps = List(
          "Ktoś krzyczy „podłoga to lawa!” — od tej sekundy nie wolno dotykać podłogi.",
          "Wszyscy w pośpiechu odrywają stopy od ziemi: na kanapę, poduszkę, krzesło.",
          "Kto dotknie podłogi, odpada. Wygrywa ten, kto jako ostatni zostanie bezpieczny."
        ),
        tipsTitle = "Zróbcie to po swojemu",
        tips = List(
          "Ustalcie najpierw, które meble są bezpieczne, a co jest poza zasięgiem.",
          "Rozłóżcie poduszki jak kamienie do przeskakiwania i spróbujcie przejść przez pokój, nie dotykając podłogi.",
          "Bezpieczeństwo przede wszystkim: usuńcie ostre rogi i nie wchodźcie na nic, co może się przewrócić."
        )
      ),
      tag = ActiveGameRules(
        name = "Berek",
        blurb = "Jedna osoba goni — to „berek”.",
        howTitle = "Jak grać",
        steps = List(
          "Wybierzcie, kto jest berkiem — szybkie odliczanie albo chóralne „nie ja!” załatwia sprawę.",
          "Berek goni pozostałych i próbuje kogoś klepnąć.",
          "Kto zostanie klepnięty, ten jest nowym berkiem. Ustalcie granice pola przed startem."
        ),
        tipsTitle = "Ciekawe odmiany",
        tips = List(
          "Berek-zamrażacz: klepnięty zastyga, dopóki wolny kolega nie przejdzie mu pod nogami.",
          "Berek-łańcuch: każdy złapany łapie berka za rękę i łańcuch rośnie.",
          "Berek-cień: zamiast dotykać, berek nadeptuje twój cień — najlepiej w słońcu."
        )
      ),
      hideSeek = ActiveGameRules(
        name = "Chowany",
        blurb = "Jeden szuka, reszta się chowa.",
        howTitle = "Jak grać",
        steps = List(
          "Jedna osoba szuka. Zasłania oczy i głośno liczy do dwudziestu.",
          "Reszta w tym czasie rozbiega się i chowa.",
          "„Pora na mnie, szukam!” — szukający szuka, aż znajdzie wszystkich."
        ),
        tipsTitle = "Ciekawe odmiany",
        tips = List(
          "Sardynki: jedna osoba się chowa, a reszta szuka — gdy ją znajdziesz, wciśnij się obok i chowaj razem z nią.",
          "Ustalcie, gdzie wolno się chować, żeby nikt nie czekał w nieskończoność w miejscu, którego nikt nie sprawdza.",
          "Kto zostanie znaleziony ostatni, szuka w kolejnej rundzie."
        )
      ),
      redLight = ActiveGameRules(
        name = "Raz, dwa, trzy — Baba Jaga patrzy",
        blurb = "Skradaj się do przodu — i zastygnij, gdy patrzy.",
        howTitle = "Jak grać",
        steps = List(
          "Jedna osoba to Baba Jaga i stoi na drugim końcu, tyłem do reszty.",
          "Gdy mówi „raz, dwa, trzy”, wszyscy skradają się naprzód; na „Baba Jaga patrzy!” odwraca się.",
          "Kto się wtedy poruszy, wraca na start. Kto pierwszy dotknie Baby Jagi, wygrywa."
        ),
        tipsTitle = "Zróbcie to po swojemu",
        tips = List(
          "Baba Jaga może bawić się tempem — długo czekać, a potem nagle się odwrócić, by złapać niecierpliwych.",
          "Spróbujcie w zwolnionym tempie albo skacząc na jednej nodze — będzie więcej śmiechu.",
          "Najlepiej dużo miejsca na dworze, ale długi korytarz też się sprawdzi."
        )
      )
    ),
    appTitle = "Tandu",
    tagline = "Wasz czas razem",
    common = Common(
      back = "Wstecz",
      playAgain = "Zagraj ponownie",
      youWin = "Wygrywasz!",
      draw = "Remis",
      player1 = "Gracz 1",
      player2 = "Gracz 2",
      confirm = "OK",
      close = "Zamknij"
    ),
    home = Home(
      suggestActivity = "Zaproponuj!",
      suggestAnother = "Inna propozycja",
      spinning = "Losowanie…",
      tools = "Narzędzia",
      activities = "Zabawy",
      installApp = "Zainstaluj aplikację"
    ),
    sides = Sides(
      play = "Zabawa",
      print = "Wydruki",
      playDesc = "Gry i zabawy na wspólny czas",
      printDesc = "Karty pracy i zeszyty ćwiczeń",
      alsoPrintable = "Też do druku",
      alsoPlayable = "Też do zabawy",
      switchLabel = "Zabawa czy wydruki"
    ),
    filters = Filters(
      games = "Gry",
      move = "Ruch",
      learn = "Nauka",
      solo = "Solo",
      two = "Dwóch",
      group = "3+",
      onTheGo = "W drodze",
      favourites = "Ulubione",
      addToFavourites = "Dodaj do ulubionych",
      removeFromFavourites = "Usuń z ulubionych",
      noFavouritesYet = "Dotknij gwiazdki przy aktywności, aby zapisać ją jako ulubioną.",
      searchPlaceholder = "Szukaj zabaw…",
      noMatches = "Brak zabaw pasujących do wyszukiwania.",
      hide = "Ukryj zabawę",
      unhide = "Pokaż zabawę",
      showHidden = "Ukryte"
    ),
    about = About(
      open = "O aplikacji",
      title = "O Tandu",
      body = "Tandu to mały pomocnik, gdy szukacie pomysłu na zabawę z dziećmi. Stuknij „Zaproponuj zabawę\", żeby wylosować coś na chybił trafił, albo przeglądaj listę. Część gier zagrasz w aplikacji, inne to pomysły do zabawy offline — idealne do auta, na kanapę albo deszczowe popołudnie.",
      privacy = "Polityka prywatności"
    ),
    installHelp = InstallHelp(
      title = "Dodaj Tandu do ekranu początkowego",
      body = "Na iPhonie lub iPadzie otwórz tę stronę w Safari (inne przeglądarki nie zainstalują aplikacji), stuknij przycisk Udostępnij na dole, a następnie wybierz „Do ekranu początkowego\". Tandu będzie się otwierać jak zwykła aplikacja — na pełnym ekranie i offline."
    ),
    menu = Menu(
      open = "Menu",
      feedback = "Prześlij opinię",
      language = "Język",
      readAloud = "Czytaj na głos"
    ),
    mode = Mode(
      choose = "Jak chcecie grać?",
      inApp = "Gra w aplikacji",
      offline = "Gra offline",
      p2p = "Gra na dwóch urządzeniach",
      lichess = "Zagraj online",
      external = "Otwórz online",
      experimentalBadge = "Beta",
      experimentalWarning = "Ta funkcjonalność jest eksperymentalna i może czasami nie działać"
    ),
    printable = Printable(
      print = "Drukuj",
      blackAndWhite = "Czarno-białe",
      blackAndWhiteHint = "Dotyczy też wszystkich innych wydruków",
      level = "Poziom",
      changeSettings = "Zmień ustawienia",
      ownSettings = "Własne ustawienia",
      pages = "Strony",
      custom = "Własne",
      answers = "Rozwiązania",
      enlarge = "Powiększ podgląd",
      code = "Kod",
      codeEdit = "Wpisz kod z wydrukowanej strony, aby wydrukować te same strony",
      codeInvalid = "Kod ma 4 litery lub cyfry, na przykład 7K2Q.",
      pageOf = (i, n) => s"Strona $i z $n",
      howToPlay = "Jak grać",
      newPages = "Nowe strony",
      bookCode = "Kod książki",
      bookCodeHint = "„Nowe strony” daje całej książce nowe strony i jeden kod, na okładce. Aby wydrukować te same strony jeszcze raz, wpisz tu ten kod."
    ),
    timer = Timer(
      name = "Stoper",
      description = "Wybierz czas i odlicz, na końcu zabrzmi sygnał",
      start = "Start",
      pause = "Pauza",
      restart = "Restart"
    ),
    paint = Paint(
      name = "Malowanie",
      description = "Rysuj palcem — wybierz kolor i do dzieła",
      clear = "Wyczyść"
    ),
    offline = Offline(
      materials = Materials(
        paperPen = "kartka + długopis",
        printer = "drukarka",
        scissors = "nożyczki",
        laminatorOptional = "laminator (opcjonalnie, do wielokrotnego użytku)",
        deck52 = "talia 52 kart",
        chessBoard = "szachownica + figury",
        checkersBoard = "warcabnica + pionki",
        board = "płaski stół",
        none = "nic — sama wyobraźnia"
      ),
      battleships = BattleshipsOff(
        printTitle = "Statki — plansze dla dwóch graczy",
        ownLabel = "Moja flota",
        enemyLabel = "Wody przeciwnika",
        rules = Rules("Jak grać", List(
          "Narysuj flotę w tajemnicy na planszy „Moja flota\" (pomiń, jeśli statki są już rozstawione). Statki stoją poziomo lub pionowo i nie mogą się stykać, nawet po skosie.",
          "Na zmianę podawajcie współrzędne (litera + cyfra). Trafienia oznaczcie ×, pudła kropką · na planszy „Wody przeciwnika\".",
          "Po trafieniu mów „trafiony\" — przeciwnik odpowiada „zatopiony\", gdy cały statek pada.",
          "Wygrywa ten, kto pierwszy zatopi całą flotę przeciwnika."
        )),
        modeAsk = "Jak chcecie zagrać w Statki?",
        sheetRule = "Statki stoją poziomo lub pionowo i nie stykają się, nawet rogami. Na zmianę strzelajcie w pole, na przykład B3.",
        form = BattleshipsForm("Plansza", "Statki", "Statki już rozstawione", "rozstawione", "Nowe ustawienie", "Łatwy", "Średni", "Trudny")
      ),
      memory = MemoryOff(
        printTitle = "Memory — karty do wycięcia",
        cutHint = "Wydrukujcie kartkę, wytnijcie po liniach, potasujcie odwrócone i grajcie.",
        rules = Rules("Jak grać", List(
          "Potasujcie karty i ułóżcie zakryte w siatce.",
          "Na zmianę: odkryj dwie karty. Jeśli pasują — zatrzymujesz parę i grasz dalej; jeśli nie — odwracasz z powrotem.",
          "Wygrywa osoba z największą liczbą par, gdy plansza jest pusta."
        )),
        form = MemoryForm("Pary", "Tył kart", "Nowy zestaw", "Memory — tył kart", "Drukujcie dwustronnie, obracając na dłuższej krawędzi.")
      ),
      hangman = HangmanOff(
        keeperTitle = "Słowo dla trzymającego telefon",
        keeperHint = "Trzymasz telefon, podglądasz słowo i je chowasz. Reszta zgaduje litery, a wisielca rysujecie na kartce.",
        reveal = "Pokaż słowo",
        hide = "Ukryj słowo",
        tap = "Stuknij, by pokazać",
        categorySetting = "Kategoria",
        categoryAny = "Dowolne słowo",
        categoryAnimals = "Zwierzęta",
        categoryFoods = "Jedzenie",
        categoryCountries = "Państwa",
        drawHint = "Za każdą złą literę dorysuj jedną część wisielca.",
        rules = Rules("Jak grać", List(
          "Ktoś wymyśla słowo (albo telefon je losuje) i rysuje na kartce kreski — po jednej na każdą literę.",
          "Reszta zgaduje litery, jedną na raz. Trafione litery wpisz na kreski; pudła wypisz z boku.",
          "Każde pudło dorysowuje kolejną część wisielca.",
          "Wygrasz, jeśli ułożycie słowo, zanim rysunek się dokończy; przegrana — gdy wisielec gotowy."
        )),
        gallowsTitle = "Jak rysować szubienicę"
      ),
      chess = ChessOff(
        rules = Rules("Jak grać", List(
          "Dwóch graczy. Białe zaczynają; gracze wykonują po jednym ruchu na zmianę.",
          "Wygrywasz dając mata królowi przeciwnika.",
          "Król pod atakiem jest „w szachu\" — następny ruch musi go z szachu uwolnić.",
          "Brak legalnych ruchów bez szacha to remis (pat)."
        )),
        pieces = Rules("Jak chodzą figury", List(
          "Pion: do przodu o jedno pole; o dwa z pozycji startowej. Bije po skosie o jedno pole.",
          "Skoczek: w kształcie litery L — dwa pola i jedno; może przeskakiwać inne figury.",
          "Goniec: dowolna liczba pól po skosie.",
          "Wieża: dowolna liczba pól w pionie lub poziomie.",
          "Hetman: dowolna liczba pól w dowolnym kierunku.",
          "Król: o jedno pole w dowolnym kierunku."
        )),
        specials = Rules("Ruchy specjalne", List(
          "Roszada: król rusza się o dwa pola w stronę wieży, a wieża przeskakuje na drugą stronę króla. Wolno, jeśli żadna z figur się nie ruszała, między nimi jest pusto i król nie przechodzi przez pole bicia.",
          "Bicie w przelocie: pion, który właśnie zrobił dwa kroki, może być zbity przez pion przeciwnika obok — tylko w następnym ruchu.",
          "Promocja: pion, który dotrze do ostatniego rzędu, zamienia się w hetmana (lub wieżę/gońca/skoczka — do wyboru)."
        )),
        printTitle = "Szachy — jak chodzą figury",
        lichessLabel = "Otwórz Lichess"
      ),
      ticTacToe = TicTacToeOff(
        rules = Rules("Jak grać", List(
          "Narysujcie siatkę 3×3 na kartce.",
          "Na zmianę stawiajcie X lub O w pustym polu.",
          "Pierwszy, który ułoży trzy w rzędzie — w poziomie, pionie lub po skosie — wygrywa."
        )),
        gomokuTipTitle = "Umiecie już?",
        gomokuTip = "Spróbujcie gomoku: większa plansza, pięć w rzędzie. Ten sam pomysł, znacznie ciekawszy."
      ),
      fourInARow = FourInARowOff(
        rules = Rules("Jak grać", List(
          "Użyjcie wydrukowanej planszy albo narysujcie siatkę 7 kratek szeroką i 6 kratek wysoką.",
          "Na zmianę wybierajcie kolumnę. Znak (X lub O) trafia na najniższe wolne pole w tej kolumnie — jakby spadł na dół.",
          "Pierwszy, który ułoży cztery w rzędzie — w poziomie, pionie lub po skosie — wygrywa.",
          "Jeśli siatka się zapełni bez czwórki, jest remis."
        ))
      ),
      solitaire = SolitaireOff(
        rules = Rules("Klondike — jak grać", List(
          "Rozłóżcie siedem kolumn: 1, 2, 3, 4, 5, 6, 7 kart. Górna karta każdej kolumny odkryta.",
          "Pozostałe karty tworzą stos rezerwowy — odkrywajcie po jednej (lub po trzy) na stos odrzucony.",
          "Na kolumnach buduj malejąco i naprzemiennie w kolorach. Sekwencję możesz przesunąć w całości. Pustą kolumnę zaczyna król.",
          "Na fundamentach buduj rosnąco wg koloru, od asa do króla. Zwycięstwo, gdy wszystkie cztery fundamenty pełne."
        )),
        setupExample = "Początkowy układ"
      ),
      categories = CategoriesOff(
        printTitle = "Państwa-Miasta — arkusz",
        categoriesLabel = "Kategoria",
        scoresLabel = "Punkty",
        totalLabel = "Suma",
        curatedNote = "Jedna litera na kolumnę. W każdej kategorii wpiszcie słowo zaczynające się na tę literę.",
        rules = Rules("Jak grać", List(
          "W każdej rundzie wylosujcie literę przyciskiem Nowa runda poniżej. Każdy wpisuje ją na górze następnej pustej kolumny.",
          "Włączcie czas (około 3 minuty). Każdy stara się wpisać po jednym haśle na kategorię, zaczynającym się na tę literę.",
          "Po czasie porównajcie: punkt za unikalne hasło; jeśli dwie osoby wpisały to samo, nikt nie dostaje punktu.",
          "Zagrajcie wszystkie kolumny. Zsumujcie punkty w wierszu Suma; wygrywa największa suma."
        )),
        form = CategoriesForm("Kategorie", "Podstawowe", "Mieszane", "Rundy", "Nowy zestaw")
      ),
      checkers = CheckersOff(
        rules = Rules("Jak grać", List(
          "Każdy gracz ma 12 pionków na czarnych polach w trzech tylnych rzędach.",
          "Pionek idzie po skosie do przodu na puste czarne pole. Bije, przeskakując sąsiada na puste pole za nim.",
          "Bicie jest obowiązkowe; wielokrotne bicia kontynuuj w jednej turze.",
          "Pionek, który dojdzie do ostatniego rzędu, zostaje damką — porusza się i bije w obie strony.",
          "Wygrasz, zbijając wszystkie pionki przeciwnika lub blokując mu ruchy."
        )),
        lichessLabel = "Otwórz lidraughts"
      ),
      sudoku = SudokuOff(
        printTitle = "Sudoku",
        sheetHint = "Wydrukuj kartkę, weź długopis i rozwiązuj. Włącz Rozwiązania, a na końcu dojdą odpowiedzi.",
        form = SudokuForm(
          size = "Rozmiar",
          symbols = "Symbole",
          symbolsShapes = "Kształty",
          symbolsDigits = "Cyfry",
          level = "Trudność",
          perPage = "Zagadek na stronie"
        ),
        rules = Rules("Jak grać", List(
          "Wypełnij planszę tak, by w każdym wierszu, każdej kolumnie i każdym kwadracie 3×3 znalazła się każda cyfra od 1 do 9 dokładnie raz.",
          "Podane cyfry są niezmienne. Używaj małych notatek przy niepewnych polach.",
          "Działaj przez eliminację: jeśli w polu pasuje tylko jedna cyfra — to jest rozwiązanie."
        ))
      ),
      maze = MazeOff(
        printTitle = "Labirynty — pomóż myszce znaleźć ser",
        sheetHint = "Wydrukuj kartkę i narysuj ołówkiem drogę od myszki do sera. Przez każdy labirynt prowadzi jedna ścieżka.",
        form = MazeForm(
          size = "Rozmiar",
          loops = "Pętle",
          loopsOff = "Brak",
          loopsFew = "Kilka",
          loopsMany = "Dużo",
          perPage = "Labiryntów na stronie",
          style = "Styl",
          styleWinding = "Kręty",
          styleBalanced = "Zrównoważony",
          styleBranchy = "Rozgałęziony",
          shapes = "Kształty",
          shapeAll = "Wszystkie",
          shapeSquare = "Kwadrat",
          shapeCircle = "Koło",
          shapeHex = "Sześciokąty"
        ),
        rules = Rules("Jak grać", List(
          "Zacznij przy myszce 🐭 i znajdź drogę do sera 🧀.",
          "Nie można przechodzić przez ściany — idź tylko otwartymi korytarzami.",
          "Ślepa uliczka? Cofnij się i spróbuj innej drogi."
        ))
      ),
      dotToDot = DotToDotOff(
        printTitle = "Połącz kropki — od 1 do końca",
        sheetHint = "Wydrukuj kartkę i łącz kropki ołówkiem, zaczynając od 1. Na końcu połącz ostatnią kropkę z pierwszą, by dokończyć obrazek.",
        rules = Rules("Jak grać", List(
          "Znajdź kropkę z numerem 1 i poprowadź linię do kropki 2, potem 3 i tak dalej.",
          "Gdy dojdziesz do ostatniej kropki, połącz ją z kropką 1.",
          "Pojawi się obrazek — możesz go pokolorować!"
        ))
      ),
      wordSearch = WordSearchOff(
        printTitle = "Wykreślanka — znajdź ukryte słowa",
        sheetHint = "Wydrukuj kartkę i zakreślaj znalezione słowa. Lista słów jest pod planszą.",
        wordsLabel = "Znajdź te słowa",
        form = WordSearchForm(
          perPage = "Zagadek na stronie",
          size = "Rozmiar",
          words = "Słowa",
          directions = "Kierunki",
          diagonal = "Na ukos",
          backwards = "Wspak"
        ),
        rules = Rules("Jak grać", List(
          "Każde słowo z listy jest ukryte w siatce liter.",
          "Słowa biegną w linii prostej — w poziomie, pionie lub po skosie, czasem wspak.",
          "Zakreślaj każde znalezione słowo i skreślaj je z listy."
        ))
      ),
      guideRobot = GuideRobotOff(
        printTitle = "Poprowadź robota",
        sheetHint = "Wydrukuj kartkę. Zapisz polecenia, które doprowadzą robota do mety, albo wykonaj program i zaznacz, gdzie robot się zatrzyma.",
        writeLabel = "Zapisz program",
        form = GuideRobotForm(
          tasks = "Zadania",
          taskWrite = "Zapisz program",
          taskStop = "Gdzie się zatrzyma?",
          perPage = "Plansz na stronie",
          size = "Rozmiar",
          commands = "Polecenia",
          arrows = "Strzałki",
          turns = "Obroty",
          walls = "Ściany",
          star = "Najpierw zbierz ⭐",
          length = "Długość programu",
          keyForward = "naprzód",
          keyLeft = "w lewo",
          keyRight = "w prawo",
          stopLabel = "Zaznacz, gdzie robot się zatrzyma"
        ),
        rules = Rules("Jak grać", List(
          "Robot 🤖 startuje na planszy. Każda plansza pokazuje, jakich poleceń użyć.",
          "Strzałki (↑ ↓ ← →): jedna kratka na strzałkę.",
          "Obroty: ↑ naprzód, ↺ w lewo, ↻ w prawo. Mała strzałka pokazuje, w którą stronę patrzy robot.",
          "Zapisz program: doprowadź robota do mety 🏁, najpierw przez gwiazdkę ⭐, jeśli jest. Ściany 🧱 blokują drogę.",
          "Gdzie się zatrzyma? Wykonaj wydrukowany program i zaznacz kratkę, na której robot stanie."
        ))
      ),
      seekAndFind = SeekAndFindOff(
        printTitle = "Wyszukiwanka — znajdź i zakreśl",
        countPrintTitle = "Wyszukiwanka — policz i zakreśl",
        sheetHint = "Wydrukuj kartkę i zakreśl wszystkie obrazki z listy — albo policz je i zakreśl właściwe liczby.",
        findLabel = "Znajdź i zakreśl:",
        countLabel = "Policz obrazki każdego rodzaju i zakreśl właściwą liczbę:",
        countSheetName = "Liczenie",
        form = SeekAndFindForm(
          task = "Zadanie",
          taskFind = "Znajdź i zakreśl",
          taskCount = "Policz",
          theme = "Motyw",
          themeAll = "Wszystkie",
          kinds = "Rodzaje obrazków",
          perKind = "Ile każdego rodzaju",
          extras = "Inne obrazki",
          layout = "Układ",
          tidy = "Równy",
          mixed = "Mieszany",
          wild = "Szalony",
          lookAlikes = "Podobne obrazki",
          showCounts = "Pokaż, ile jest do znalezienia",
          answer = "Odpowiedź",
          answerCircle = "Zakreśl liczbę",
          answerWrite = "Wpisz liczbę",
          countWriteTitle = "Wyszukiwanka — policz i zapisz",
          countWriteLabel = "Policz obrazki każdego rodzaju i wpisz liczbę w okienko:"
        ),
        rules = Rules("Jak grać", List(
          "Spójrz na listę u góry kartki.",
          "Odszukaj w scenie każdy pasujący obrazek i zakreśl go.",
          "Na kartce z liczeniem policz obrazki każdego rodzaju i zakreśl właściwą liczbę obok."
        ))
      )
    ),
    ticTacToe = TicTacToe(
      name = "Kółko i krzyżyk",
      description = "Klasyk 3 w rzędzie lub Gomoku 5 w rzędzie.",
      turn = "Tura",
      wins = "wygrywa!",
      chooseVariant = "Wybierz grę",
      changeVariant = "Zmień grę",
      classic = TttVariant("Klasyk", "Plansza 3×3, 3 w rzędzie wygrywa. Szybkie i proste."),
      gomoku = TttVariant("Gomoku", "Plansza 10×10, 5 w rzędzie. Trudniejsza strategia."),
      form = TttForm("Gra", "Kółko i krzyżyk (3×3)", "Gomoku (pięć w rzędzie)", "Plansze na stronie", "Plansza", countedPl("plansza", "plansze", "plansz"))
    ),
    rollAndDraw = RollAndDraw(
      name = "Rzuć i rysuj",
      theme = "Motyw",
      roll = "Rzut",
      note = "Rzuć kostką raz dla każdego rzędu i narysuj część z tą samą liczbą. Potem rzuć znowu dla następnego rzędu!",
      newChart = "Nowe tabele",
      rows = RollRows("Ciało", "Oczy", "Buzia", "Ręce", "Nogi", "Na głowie"),
      monster = RollTheme("Potwór", "Wylosuj potwora", "Tu narysuj swojego potwora", "Mój potwór ma na imię"),
      robot = RollTheme("Robot", "Wylosuj robota", "Tu narysuj swojego robota", "Mój robot ma na imię"),
      alien = RollTheme("Kosmita", "Wylosuj kosmitę", "Tu narysuj swojego kosmitę", "Mój kosmita ma na imię"),
      rules = Rules("Jak grać", List(
        "Potrzebujesz kostki do gry, ołówka i kredek. Każde dziecko dostaje swoją kartkę.",
        "Rzuć kostką dla pierwszego rzędu, czyli ciała. Znajdź kolumnę z taką samą liczbą oczek i narysuj to ciało w dużej ramce.",
        "Rzucaj znowu dla każdego następnego rzędu i dorysuj tę część.",
        "Szare przerywane kształty pokazują tylko, gdzie część łączy się z ciałem. Nie rysuj ich.",
        "Na koniec pokoloruj swoją postać i nadaj jej imię."
      ))
    ),
    dotsAndBoxes = DotsAndBoxes(
      name = "Kropki i kwadraty",
      note = "Na zmianę łączcie kreską dwie sąsiednie kropki. Kto domknie kwadrat, wpisuje w nim swój inicjał i rysuje jeszcze raz. Wygrywa ten, kto ma więcej kwadratów.",
      rules = Rules("Jak grać", List(
        "Grają dwie osoby. Każda ma swój długopis, najlepiej w innym kolorze.",
        "Na zmianę rysujcie kreskę między dwiema sąsiednimi kropkami: w poziomie albo w pionie, nie po skosie.",
        "Kto domknie czwarty bok kwadratu, wpisuje w nim swój inicjał i rysuje kolejną kreskę.",
        "Gdy wszystkie kwadraty są zamknięte, policzcie je. Wygrywa ten, kto ma ich więcej."
      ))
    ),
    paperSoccer = PaperSoccer(
      name = "Piłkarzyki",
      field = "Boisko",
      note = "Ruch to kreska do sąsiedniej kropki, także po skosie. Nie rysuj po kreskach ani wzdłuż bandy. Piłka odbija się od bandy i od kropek, przez które już przeszła: wtedy ruszasz jeszcze raz. Strzel gola rywalowi. Kto nie ma ruchu, przegrywa.",
      rules = Rules("Jak grać", List(
        "Piłka zaczyna na dużej kropce. W swoim ruchu przesuń ją do sąsiedniej kropki: w pionie, w poziomie albo po skosie.",
        "Nie wolno rysować po kresce, która już jest, ani wzdłuż bandy.",
        "Jeśli piłka trafi na kropkę, przez którą już przeszła, albo na bandę, odbija się i ruszasz jeszcze raz.",
        "Wygrywa ten, kto strzeli gola do bramki rywala. Kto nie ma ruchu, przegrywa."
      ))
    ),
    fourInARow = FourInARow(
      name = "Cztery w rzędzie",
      description = "Wrzucaj krążki i ułóż cztery w linii przed przeciwnikiem.",
      turn = "Tura",
      wins = "wygrywa!",
      chooseOpponent = "Z kim grasz?",
      changeOpponent = "Zmień przeciwnika",
      friend = TttVariant("Dwóch graczy", "Grajcie na zmianę na jednym urządzeniu."),
      computer = TttVariant("Z komputerem", "Zagraj sam przeciwko komputerowi."),
      you = "Ty",
      thinking = "Komputer myśli…",
      computerWins = "Komputer wygrywa!"
    ),
    battleships = Battleships(
      name = "Statki",
      description = "Zatop flotę przeciwnika na planszy 10×10.",
      yourTurn = "Twoja tura",
      fireAt = "Wybierz pole na planszy przeciwnika, by strzelić.",
      hit = "Trafiony!",
      miss = "Pudło.",
      sunk = "Statek zatopiony!",
      allSunk = "Flota zatopiona!",
      showMyBoard = "Pokaż moją planszę",
      hideMyBoard = "Ukryj moją planszę",
      enemyBoard = "Wody przeciwnika",
      endTurn = "Zakończ turę",
      p2p = BattleshipsP2P(
        title = "Gra na dwóch urządzeniach",
        intro = "Połącz dwa telefony, żeby zagrać z ukrytymi planszami. Jedno urządzenie tworzy grę, drugie dołącza tym samym kodem.",
        create = "Utwórz grę",
        join = "Dołącz",
        connect = "Połącz",
        shareCode = "Podaj ten kod drugiemu urządzeniu",
        enterCode = "Wpisz kod z drugiego urządzenia",
        waiting = "Czekam na drugie urządzenie…",
        yourTurn = "Twoja tura",
        opponentTurn = "Tura przeciwnika",
        waitingShot = "Czekam na strzał przeciwnika…",
        waitingResolve = "Czekam na wynik…",
        youWin = "Wygrywasz!",
        youLose = "Przegrywasz."
      )
    ),
    wordAssociation = WordAssociation(
      name = "Skojarzenia",
      description = "Powiedz pierwsze słowo, które przychodzi ci do głowy.",
      hint = "Grajcie po kolei. Każdy mówi pierwsze słowo, które kojarzy mu się z poprzednim.",
      nextWord = "Nowe słowo"
    ),
    categoriesGame = Categories(
      name = "Kategorie",
      description = "Wymieniajcie rzeczy z kategorii, wszystkie na podaną literę.",
      hint = "Po kolei. Kto się zatnie albo powtórzy — przegrywa rundę.",
      next = "Nowa runda",
      startingWith = "na literę"
    ),
    solitaire = Solitaire(
      name = "Pasjans",
      description = "Klasyczna karciana gra dla jednego.",
      undo = "Cofnij",
      newGame = "Nowa gra"
    ),
    memory = Memory(
      name = "Memory",
      description = "Znajdź pary obrazków. Grajcie na zmianę.",
      turn = "Ruch",
      wins = "wygrywa!",
      chooseVariant = "Wybierz rozmiar",
      changeVariant = "Zmień rozmiar",
      easy = MemoryVariant("Łatwy", "6 par — krótka rozgrzewka."),
      medium = MemoryVariant("Średni", "8 par — prawdziwa gra."),
      hard = MemoryVariant("Trudny", "12 par — dla bystrych oczu.")
    ),
    hangman = Hangman(
      name = "Wisielec",
      description = "Zgadnij słowo, litera po literze.",
      livesLeft = "Życia:",
      newWord = "Nowe słowo",
      youWon = "Udało się!",
      youLost = "Koniec prób."
    ),
    checkers = Checkers(
      name = "Warcaby",
      description = "Zbij wszystkie pionki przeciwnika albo go zablokuj.",
      turn = "Tura"
    ),
    chess = Chess(
      name = "Szachy",
      description = "Klasyczna gra strategiczna.",
      turn = "Tura",
      check = "Szach!"
    ),
    twentyQuestions = TwentyQuestions(
      name = "20 pytań",
      description = "Ktoś wymyśla rzecz. Reszta zgaduje, zadając 20 pytań tak/nie.",
      hint = "Trzymający hasło: stuknij „Pokaż\", podejrzyj słowo i ukryj. Stukaj „Pytanie!\" przy każdym pytaniu.",
      hidden = "🤫 ukryte",
      reveal = "Pokaż",
      hide = "Ukryj",
      questionsLeft = "Pytań zostało:",
      askedOne = "Pytanie!",
      undo = "−1",
      outOfQuestions = "Koniec pytań! Czas zgadywać.",
      newWord = "Nowe słowo"
    ),
    storyBuilding = StoryBuilding(
      name = "Budowanie historii",
      description = "Wymyślcie wspólnie historię, kawałek po kawałku.",
      hint = "Bez pomocy aplikacji — same zasady. Po kolei, zobaczcie, dokąd zaprowadzi was opowieść.",
      howTitle = "Jak grać",
      step1 = "Ktoś zaczyna — jednym słowem albo jednym zdaniem.",
      step2 = "Po kolei każdy dodaje kolejny kawałek, który ciągnie historię dalej.",
      step3 = "Starajcie się, żeby miało sens. Śmiejcie się, gdy nie ma.",
      variantsTitle = "Wybierzcie wariant",
      variantWord = "Po jednym słowie — szybko, chaotycznie, świetne na krótkie zabawy.",
      variantSentence = "Po jednym zdaniu — wolniej, ale powstaje dłuższa opowieść."
    ),
    lastLetter = LastLetter(
      name = "Ostatnia litera",
      description = "Każde słowo zaczyna się od ostatniej litery poprzedniego.",
      hint = "Po kolei. Powiedz słowo zaczynające się na ostatnią literę poprzedniego. Bez powtórek.",
      newLetter = "Nowa litera"
    ),
    wouldYouRather = WouldYouRather(
      name = "Co wolisz",
      description = "Wybierz między dwoma szalonymi opcjami — i powiedz dlaczego.",
      hint = "Przeczytajcie obie. Każdy wybiera jedną i mówi dlaczego. Nie ma złych odpowiedzi.",
      prefix = "Wolisz...",
      or = "czy",
      next = "Nowy dylemat"
    ),
    dice = Dice(
      name = "Wirtualne kości",
      description = "Rzucaj kośćmi, gdy prawdziwe się zgubiły",
      roll = "Rzuć",
      dice = "Kości",
      sides = "Ścianki",
      lastRolls = "Ostatnie rzuty",
      total = "Suma"
    ),
    sudoku = Sudoku(
      name = "Sudoku",
      description = "Wypełnij siatkę 9×9 tak, by każdy wiersz, kolumna i kwadrat miał 1–9.",
      chooseVariant = "Wybierz poziom",
      changeVariant = "Zmień poziom",
      newGame = "Nowa gra",
      undo = "Cofnij",
      pencil = "Notatka",
      assist = "Podpowiedzi",
      emoji4 = SudokuVariant("Obrazki 4×4", "Cztery obrazki — idealne dla maluchów."),
      emoji6 = SudokuVariant("Obrazki 6×6", "Sześć obrazków — o krok dalej."),
      easy = SudokuVariant("Łatwe", "Więcej podpowiedzi — przyjazny start."),
      medium = SudokuVariant("Średnie", "Mniej podpowiedzi — prawdziwe wyzwanie."),
      hard = SudokuVariant("Trudne", "Mało podpowiedzi — dla wytrawnych.")
    ),
    minesweeper = Minesweeper(
      name = "Saper",
      description = "Odkryj planszę, nie wchodząc na minę.",
      chooseVariant = "Wybierz rozmiar",
      changeVariant = "Zmień rozmiar",
      newGame = "Nowa gra",
      playing = "Uważaj na miny…",
      youWon = "Czysto!",
      youLost = "Bum!",
      revealMode = "Odkryj",
      flagMode = "Flaga",
      easy = MinesweeperVariant("Łatwy", "9×9 z 10 minami."),
      medium = MinesweeperVariant("Średni", "12×12 z 25 minami."),
      hard = MinesweeperVariant("Trudny", "16×12 z 40 minami.")
    ),
    dotToDot = DotToDot(
      name = "Połącz kropki",
      description = "Łącz ponumerowane kropki, by odkryć obrazek.",
      instruction = "Dotykaj kropek po kolei, zaczynając od 1 — obrazek sam się pojawi.",
      won = "Obrazek odkryty! ✨",
      newGame = "Nowy obrazek",
      form = DotForm(
        dots = "Kropki",
        upTo15 = "Do 15",
        upTo30 = "Do 30",
        upTo45 = "Do 45",
        scene = "Scena",
        themes = DotThemes(
          sea = "Pod wodą",
          farm = "Na wsi",
          forest = "W lesie",
          jungle = "W dżungli",
          space = "W kosmosie",
          garden = "W ogrodzie",
          town = "W mieście",
          sky = "Na niebie",
          winter = "Zima",
          dinosaurs = "Dinozaury"
        ),
        perPage = "Zagadek na stronie",
        presetEasy = "Łatwy",
        presetMedium = "Średni",
        presetHard = "Trudny",
        newSheet = "Nowa karta"
      )
    ),
    letterTracing = LetterTracing(
      name = "Pisanie po śladzie",
      description = "Ćwicz pisanie liter i cyfr.",
      instruction = "Pisz palcem po szarym wzorze.",
      previous = "Poprzedni",
      next = "Następny",
      upper = "Wielkie litery",
      lower = "Małe litery",
      numbers = "Cyfry",
      random = "Losowo",
      printTitle = "Pisanie po śladzie — karta do druku",
      form = TraceForm(
        what = "Co pisać",
        ownText = "Własny tekst",
        text = "Tekst",
        placeholder = "np. A-, m-p, Ola",
        pairs = "Pary (Aa)",
        pictureWords = "Słowa z obrazkiem",
        guide = "Pomoc",
        trace = "Po śladzie",
        fade = "Coraz słabiej",
        write = "Samodzielnie",
        size = "Wielkość",
        big = "Duże",
        medium = "Średnie",
        small = "Małe",
        cols2 = "2 kolumny",
        random = "Losowa kolejność",
        presetEasy = "Łatwy",
        presetMedium = "Średni",
        presetHard = "Trudny",
        newSheet = "Nowa karta"
      )
    ),
    seekAndFind = SeekAndFind(
      name = "Wyszukiwanka",
      description = "Wypatrz ukryte obrazki w zatłoczonej scenie.",
      seekMode = "Znajdź wszystkie",
      seekModeDesc = "Stuknij każdy obrazek z listy.",
      countMode = "Ile ich jest?",
      countModeDesc = "Policz obrazki i wybierz liczbę.",
      instruction = "Znajdź i stuknij wszystkie obrazki z listy powyżej.",
      countInstruction = "Policz uważnie, a potem stuknij właściwą liczbę.",
      howMany = "Ile jest {}?",
      won = "Znalazłeś wszystkie! 👀",
      countWon = "Zgadza się! 🎉",
      newGame = "Nowa plansza",
      easy = "Łatwy",
      medium = "Średni",
      hard = "Trudny"
    ),
    maze = Maze(
      name = "Labirynt",
      description = "Pomóż myszce znaleźć ser.",
      instruction = "Przesuwaj palcem lub przeciągaj, by zaprowadzić myszkę do sera — strzałki też działają.",
      won = "Ser znaleziony! 🧀",
      clearPath = "Wyczyść drogę",
      newGame = "Nowy labirynt",
      easy = MazeVariant("Łatwy", "10×10 z łagodnymi pętlami."),
      medium = MazeVariant("Średni", "16×16, jedna droga."),
      hard = MazeVariant("Trudny", "24×24, prawdziwy labirynt.")
    ),
    wordSearch = WordSearch(
      name = "Wykreślanka",
      description = "Znajdź ukryte słowa w siatce liter.",
      instruction = "Przeciągaj palcem po literach, by zaznaczyć słowo — w poziomie, pionie lub po skosie.",
      foundLabel = "Znaleziono",
      won = "Znalazłeś wszystkie! 🔍",
      newGame = "Nowa plansza",
      easy = WordSearchVariant("Łatwy", "8×8, 6 słów, w poziomie i pionie."),
      medium = WordSearchVariant("Średni", "11×11, 8 słów, ze skosami."),
      hard = WordSearchVariant("Trudny", "13×13, 10 słów, w każdą stronę.")
    ),
    guideRobot = GuideRobot(
      name = "Poprowadź robota",
      description = "Ułóż strzałki i doprowadź robota do mety.",
      instruction = "Dotykaj strzałek, by ułożyć trasę, a potem naciśnij Start, by wysłać robota.",
      instructionTurns = "Dotykaj „naprzód” i przycisków obrotu, by sterować robotem, potem naciśnij Start.",
      programLabel = "Twój program",
      emptyProgram = "Dotykaj strzałek poniżej, by dodać kroki.",
      run = "Start ▶",
      undo = "Cofnij",
      clear = "Wyczyść",
      starHint = "Przejedź przez gwiazdkę ⭐ przed dotarciem do mety 🏁.",
      won = "Robot dotarł! 🤖",
      crashed = "Bęc! Robot wpadł na ścianę. Spróbuj jeszcze raz.",
      missed = "Robot nie dotarł do mety. Spróbuj jeszcze raz.",
      missedStar = "Najpierw zabierz gwiazdkę ⭐! Spróbuj jeszcze raz.",
      tryAgain = "Spróbuj jeszcze raz",
      newGame = "Nowa plansza",
      easy = GuideRobotVariant("Łatwy", "5×5, wolna droga do mety."),
      medium = GuideRobotVariant("Średni", "6×6 ze ścianami do ominięcia."),
      hard = GuideRobotVariant("Trudny", "6×6 — zabierz gwiazdkę, potem meta.")
    ),
    wordBuilder = WordBuilder(
      name = "Czytaj i pisz",
      description = "Układaj słowa i wybieraj pasujące obrazki.",
      easy = WordBuilderLevel("Łatwy", "Krótkie słowa, bez dodatkowych liter."),
      medium = WordBuilderLevel("Średni", "Dłuższe słowa, kilka dodatkowych liter."),
      hard = WordBuilderLevel("Trudny", "Długie słowa z dodatkowymi literami."),
      correct = "Super!",
      nextWord = "Następne słowo",
      skip = "Pomiń",
      printTitle = "Czytaj i pisz — karta do druku",
      form = WordForm(
        types = "Rodzaje stron",
        words = "Słowa",
        short = "Krótkie",
        medium = "Średnie",
        long = "Długie",
        caps = "Wielkie litery",
        mix = "Mieszaj rodzaje na stronie",
        newSheet = "Nowe słowa",
        spell = WordPageText("Ułóż słowo", "Z liter ułóż słowo do obrazka."),
        missing = WordPageText("Brakujące litery", "Wpisz brakujące litery. Potrzebne litery są pod słowem."),
        read = WordPageText("Przeczytaj i zakreśl", "Przeczytaj słowo. Zakreśl jego obrazek."),
        matchUp = WordPageText("Połącz", "Połącz linią każde słowo z jego obrazkiem."),
        secret = WordPageText("Tajne słowo", "Wpisz pierwszą literę każdego obrazka. Narysuj słowo, które wyszło."),
        cross = WordPageText("Krzyżówka obrazkowa", "Wpisz nazwę każdego obrazka w kratki. → poziomo, ↓ pionowo."),
        draw = "narysuj"
      )
    ),
    mathPractice = MathPractice(
      name = "Matematyka",
      description = "Liczenie, dodawanie i odejmowanie.",
      easy   = MathPracticeLevel("Łatwy",   "Liczenie i porównywanie z obrazkami, do 10."),
      medium = MathPracticeLevel("Średni",  "Dodawanie i odejmowanie do 10."),
      hard   = MathPracticeLevel("Trudny",  "Do 20 z brakującą liczbą."),
      howMany = "Ile?",
      pickGroup = "Wybierz pasującą grupę",
      correct = "Brawo!",
      nextProblem = "Następne",
      skip = "Pomiń",
      printTitle = "Matematyka — karta pracy",
      printHint = "Wybierz rodzaje stron i liczby, potem drukuj.",
      plus = "plus",
      minus = "minus",
      equals = "równa się",
      whatNumber = "ile",
      compare = "jest większe czy mniejsze niż",
      form = MathForm(
        types = "Rodzaje stron",
        numbers = "Liczby do",
        crossing = "Przekraczanie dziesiątki",
        pictures = "Obrazki",
        upTo = "Do",
        start = "START",
        newSheet = "Nowe zadania",
        practice = MathPageText("Ćwiczenia", "Wpisz wyniki."),
        word = MathPageText("Tajne słowo", "Policz każde działanie. Znajdź wynik w kluczu i wpisz jego literę do kratki."),
        pyramids = MathPageText("Piramidy liczbowe", "Każda cegiełka to suma dwóch cegiełek pod nią. Uzupełnij puste cegiełki."),
        path = MathPageText("Labirynt z działaniami", "Narysuj linię od STARTU do flagi. Przez bramkę przejdziesz tylko wtedy, gdy jej działanie daje liczbę z kółka."),
        pathPictures = "Narysuj linię od STARTU do flagi. Przez bramkę przejdziesz tylko wtedy, gdy jest w niej tyle rzeczy, ile pokazuje liczba w kółku.",
        practicePictures = "Policz i wpisz wyniki. Przy minusie najpierw skreśl tyle rzeczy.",
        scales = MathPageText("Wagi", "Obie strony ważą tyle samo. Wpisz brakujący ciężarek.")
      )
    ),
    clock = Clock(
      name = "Zegar",
      description = "Odczytuj godziny z zegara.",
      matchName = "Odczytaj zegar",
      matchDesc = "Dopasuj zegar wskazówkowy i cyfrowy, co kwadrans.",
      todName = "Pora dnia",
      todDesc = "Nazwij porę dnia na podstawie godziny.",
      formatLabel = "Zegar",
      format12 = "12-godzinny",
      format24 = "24-godzinny",
      whatTime = "Która godzina?",
      pickClock = "Wybierz pasujący zegar",
      partOfDay = "Jaka to pora dnia?",
      morning = "Rano",
      afternoon = "Popołudnie",
      evening = "Wieczór",
      night = "Noc",
      correct = "Brawo!",
      next = "Dalej",
      skip = "Pomiń"
    ),
    reading = Reading(
      name = "Czytanie",
      description = "Przeczytaj razem klasykę.",
      hint = "Poniżej znajdziesz kilka inspiracji.",
      search = "Szukaj",
      freeEbook = "E-book",
      bandTots = "0–3 lat",
      bandPicture = "3–6 lat",
      bandChapter = "5–9 lat",
      bandOlder = "8+ lat"
    ),
    memoryChain = MemoryChain(
      name = "Pociąg pamięci",
      description = "Powtórz całą listę i dodaj jedną rzecz.",
      hint = "Gracie po kolei. Każdy powtarza po kolei wszystko, co już padło, i dodaje jedną nową rzecz. Pomylisz kolejność — odpadasz.",
      newTheme = "Nowy temat"
    ),
    iSpy = ISpy(
      name = "Widzę coś",
      description = "Wypatrz coś w pobliżu i podaj jedną wskazówkę.",
      hint = "Gra na spostrzegawczość — najlepiej z rzeczami, które wszyscy teraz widzicie.",
      howTitle = "Jak grać",
      step1 = "Jeden gracz po cichu wybiera coś, co wszyscy widzą.",
      step2 = "Podaje jedną wskazówkę, np. „Widzę coś czerwonego”.",
      step3 = "Reszta zgaduje na głos. Kto trafi pierwszy, wybiera następną rzecz.",
      tipsTitle = "Pomysły na wskazówki",
      tip1 = "Po kolorze, kształcie, wielkości albo z czego jest zrobione.",
      tip2 = "Albo po pierwszej literze: „…coś na literę B”."
    ),
    workbook = Workbook(
      name = "Książeczka zadań",
      bannerTitle = "Wydrukuj książeczkę zadań",
      bannerSubtitle = "Za każdym razem nowy zestaw — wybierz, wydrukuj, gotowe.",
      noBooksYet = "Nie ma jeszcze żadnej książeczki. Stwórz pierwszą — wystarczy kilka dotknięć.",
      createBook = "Stwórz książeczkę",
      unnamedBook = "Bez nazwy",
      deleteBook = "Usuń książeczkę",
      deleteConfirmBody = "Usunąć „{}”? Tego nie da się cofnąć.",
      replaceWithPreset = "Zastąp zestawem",
      age45 = "4–5 lat",
      age67 = "6–7 lat",
      age8plus = "8+ lat",
      travel = "W podróż",
      mathBoost = "Trening liczenia",
      emptyPreset = "Pusta",
      coverPage = "Okładka",
      namePlaceholder = "Nazwa książeczki",
      emojiLabel = "Obrazek książeczki",
      printBook = "Drukuj książeczkę",
      printingBook = "Przygotowuję…",
      addPages = "Dodaj strony",
      empty = "Wybierz zestaw albo dodaj strony.",
      previewLabel = "Podgląd",
      fewer = "Mniej",
      more = "Więcej",
      paperName = "Kartka",
      paperBlank = "Czysta",
      paperLined = "W linie",
      paperSquared = "W kratkę",
      paperHandwriting = "W trzy linie",
      paperKind = "Rodzaj",
      paperSize = "Rozmiar",
      paperSmall = "Mały",
      paperMedium = "Średni",
      paperLarge = "Duży",
      paperDescription = "Czyste kartki, w linie, w kratkę i w trzy linie — do druku.",
      reorder = "Zmień kolejność",
      share = "Udostępnij",
      shareCopied = "Link skopiowany!",
      shareManual = "Nie udało się skopiować automatycznie — skopiuj ten link ręcznie:",
      saveFailed = "Nie udało się zapisać — pamięć przeglądarki może być pełna lub zablokowana. Ostatnie zmiany mogą nie zostać zachowane.",
      exportBooks = "Eksportuj wszystkie",
      importBooks = "Wczytaj z pliku",
      importFailed = "To nie jest plik z książeczkami."
    ),
    catalog = Catalog(
      title = "Katalog wydruków",
      intro = "Wszystko, co Tandu może wydrukować. Dotknij strony, aby ją otworzyć.",
      printTitle = "Co chcesz wydrukować?",
      printCatalog = "Drukuj katalog",
      printCatalogText = "Wszystkie przykładowe strony, po 9 na kartce A4, każda ze swoim numerem. Wybierz z dzieckiem na papierze, a potem znajdź tu numer.",
      open = "Otwórz",
      addToWorkbook = "Dodaj do książeczki",
      newBook = "Nowa książeczka",
      openBook = "Otwórz książeczkę",
      noBook = "Brak książeczki",
      chooseBook = "Wybierz książeczkę",
      changeBook = "Zmień książeczkę",
      addTo = "Dodaj do „{}”",
      addToNewBook = "Dodaj do nowej książeczki",
      showBook = "Pokaż karty w książeczce",
      inBook = "w książeczce",
      remove = "Usuń",
      bookEmpty = "Ta książeczka nie ma jeszcze kart. Otwórz stronę z katalogu i dotknij „Dodaj do książeczki”.",
      sheetCount = countedPl("karta", "karty", "kart"),
      pageCount = countedPl("strona", "strony", "stron"),
      homeDesc = "Wszystkie karty do druku na jednej stronie — niech dziecko wybierze.",
      countCircle = "Policz i zakreśl",
      countWrite = "Policz i wpisz",
      numbers = "Liczby",
      filterAll = "Wszystko",
      worksheets = "Karty pracy",
      toPlay = "Do zabawy"
    )
  )

  val es: Strings = Strings(
    drawAndGuess = DrawAndGuess(
      name = "Dibuja y adivina",
      description = "Dibuja la palabra secreta y deja que los demás adivinen.",
      handoff = "Pasa el dispositivo al artista — ¡solo él puede mirar!",
      showWord = "Mostrar mi palabra",
      yourWordIs = "Tu palabra secreta:",
      secretHint = "No la digas — ¡dibújala!",
      startDrawing = "Empezar a dibujar",
      peek = "Espiar",
      guessed = "¡Lo adivinaron! 🎉",
      giveUp = "Mostrar la palabra",
      theWordWas = "La palabra era:",
      nextRound = "Siguiente artista"
    ),
    jigsaw = Jigsaw(
      name = "Puzle",
      description = "Une las piezas para recomponer la imagen.",
      instruction = "Arrastra las piezas al tablero para completar la imagen.",
      newPicture = "Nueva imagen",
      shuffle = "Mezclar",
      peek = "Ver pista",
      photo = "Tu foto",
      won = "¡Lo lograste! 🎉",
      easy = JigsawVariant("Fácil", "9 piezas — un comienzo suave."),
      medium = JigsawVariant("Medio", "16 piezas — un puzle de verdad."),
      hard = JigsawVariant("Difícil", "25 piezas — para los pacientes.")
    ),
    freezeDance = FreezeDance(
      name = "Baile congelado",
      description = "¡Baila con la música y congélate cuando pare!",
      instruction = "Pulsa Empezar y baila. Cuando la música pare, ¡congélate! El último en moverse se salta la ronda.",
      start = "Poner música ▶",
      stop = "Parar",
      danceCue = "¡A bailar! 🕺",
      freezeCue = "¡Congelado! 🧊",
      srcSynth = "Integrada",
      srcSongs = "Canciones",
      synthHint = "Una melodía divertida y distinta cada vez: sin ajustes, funciona sin conexión.",
      songsHint = "Toca una canción para cargarla — o añade la tuya abajo.",
      pasteLabel = "O pega un enlace",
      linkPlaceholder = "Enlace de YouTube o audio…",
      linkLoad = "Cargar",
      linkInvalid = "No se pudo leer el enlace. Prueba un enlace de YouTube o un enlace directo .mp3.",
      ytAdsNote = "Atención: YouTube puede mostrar anuncios que interrumpan el juego.",
      uploadLabel = "O usa un archivo de este dispositivo",
      uploadButton = "Elige una canción…",
      freeMusicLabel = "¿Sin archivo? Música gratis:",
      addOwn = "Usar un enlace o archivo"
    ),
    hotPotato = HotPotato(
      name = "La patata caliente",
      description = "¡Pásala rápido y que no te pille con ella cuando pare la música!",
      instruction = "Id pasando la patata —cualquier objeto pequeño y blando— en círculo mientras suena la música. Se corta en un momento al azar, y quien la tenga en ese instante queda pillado. Toca Jugar otra vez para la siguiente ronda.",
      start = "Poner música ▶",
      again = "Jugar otra vez",
      stop = "Parar",
      passCue = "¡Pásala! 🥔",
      caughtCue = "¡Pillado! 💥"
    ),
    activeGames = ActiveGames(
      name = "Juegos de movimiento",
      description = "Juegos de toda la vida para corretear ahora mismo: sin material y sin preparativos.",
      lava = ActiveGameRules(
        name = "El suelo es lava",
        blurb = "Hagas lo que hagas, no toques el suelo.",
        howTitle = "Cómo se juega",
        steps = List(
          "Alguien grita «¡el suelo es lava!» y, desde ese instante, está prohibido tocar el suelo.",
          "Todos corren a subirse a algo: un sofá, un cojín, una silla.",
          "Quien toca el suelo queda eliminado. Gana el último que siga a salvo."
        ),
        tipsTitle = "Hazlo a tu manera",
        tips = List(
          "Acordad primero qué muebles valen como zona segura y cuáles quedan fuera.",
          "Repartid cojines como piedras y cruzad la habitación entera sin pisar el suelo.",
          "Seguridad ante todo: apartad las esquinas peligrosas y no os subáis a nada que pueda volcar."
        )
      ),
      tag = ActiveGameRules(
        name = "El pilla-pilla",
        blurb = "Uno la liga y persigue a los demás.",
        howTitle = "Cómo se juega",
        steps = List(
          "Elegid quién la liga — un conteo rápido o un coro de «¡yo no!» lo decide.",
          "Quien la liga persigue a los demás e intenta tocar a alguien.",
          "A quien toque, se la liga. Acordad los límites del terreno antes de empezar."
        ),
        tipsTitle = "Variantes divertidas",
        tips = List(
          "Pilla-pilla congelado: el tocado se queda congelado hasta que un compañero pasa por debajo de sus piernas.",
          "Pilla-pilla en cadena: cada uno que es tocado se da la mano con quien la liga y la cadena crece.",
          "Pilla-pilla de sombras: en vez de tocar, hay que pisar la sombra del otro — mejor a pleno sol."
        )
      ),
      hideSeek = ActiveGameRules(
        name = "El escondite",
        blurb = "Uno cuenta mientras los demás se esconden.",
        howTitle = "Cómo se juega",
        steps = List(
          "Una persona se la queda: se tapa los ojos y cuenta en voz alta hasta veinte.",
          "Los demás se esconden mientras tanto.",
          "«¡Listos o no, allá voy!» — quien cuenta busca hasta encontrar a todos."
        ),
        tipsTitle = "Variantes divertidas",
        tips = List(
          "Sardinas: solo uno se esconde y los demás buscan — cuando lo encuentres, métete con él sin que se note.",
          "Acordad dónde se puede esconder, para que nadie espere eternamente en un sitio que nadie mira.",
          "El último en ser encontrado se la queda en la ronda siguiente."
        )
      ),
      redLight = ActiveGameRules(
        name = "Un, dos, tres, al escondite inglés",
        blurb = "Avanza a hurtadillas… y congélate cuando se gire.",
        howTitle = "Cómo se juega",
        steps = List(
          "Una persona se la queda y se pone al fondo, de espaldas a los demás.",
          "Mientras dice «un, dos, tres, al escondite inglés», todos avanzan; al terminar, se gira de golpe.",
          "A quien pille moviéndose, vuelve a la salida. El primero en tocarle gana y se la queda."
        ),
        tipsTitle = "Hazlo a tu manera",
        tips = List(
          "Quien la liga puede jugar con el ritmo — recitar despacio y girarse de repente para pillar pies traviesos.",
          "Probad a cámara lenta o a la pata coja, para reír más.",
          "Lo mejor es mucho espacio al aire libre, pero un pasillo largo también vale."
        )
      )
    ),
    appTitle = "Tandu",
    tagline = "Vuestro tiempo juntos",
    common = Common(
      back = "Atrás",
      playAgain = "Jugar otra vez",
      youWin = "¡Ganaste!",
      draw = "Empate",
      player1 = "Jugador 1",
      player2 = "Jugador 2",
      confirm = "OK",
      close = "Cerrar"
    ),
    home = Home(
      suggestActivity = "Sugerir!",
      suggestAnother = "Otra sugerencia",
      spinning = "Eligiendo…",
      tools = "Herramientas",
      activities = "Actividades",
      installApp = "Instalar app"
    ),
    sides = Sides(
      play = "Jugar",
      print = "Imprimir",
      playDesc = "Juegos y cosas para hacer juntos",
      printDesc = "Fichas y cuadernos",
      alsoPrintable = "También para imprimir",
      alsoPlayable = "También para jugar",
      switchLabel = "Jugar o imprimir"
    ),
    filters = Filters(
      games = "Juegos",
      move = "Moverse",
      learn = "Aprender",
      solo = "Solo",
      two = "Dos",
      group = "3+",
      onTheGo = "En camino",
      favourites = "Favoritos",
      addToFavourites = "Añadir a favoritos",
      removeFromFavourites = "Quitar de favoritos",
      noFavouritesYet = "Toca la estrella en una actividad para guardarla como favorita.",
      searchPlaceholder = "Buscar actividades…",
      noMatches = "Ninguna actividad coincide con tu búsqueda.",
      hide = "Ocultar actividad",
      unhide = "Mostrar actividad",
      showHidden = "Ocultas"
    ),
    about = About(
      open = "Acerca de",
      title = "Acerca de Tandu",
      body = "Tandu es un pequeño ayudante para elegir algo divertido que hacer con los niños. Toca \"Sugerir actividad\" para una idea al azar, o explora la lista. Algunos juegos se juegan en la app, otros son ideas para hacer sin pantalla — perfectos para el coche, el sofá o una tarde lluviosa.",
      privacy = "Política de privacidad"
    ),
    installHelp = InstallHelp(
      title = "Añade Tandu a la pantalla de inicio",
      body = "En iPhone o iPad, abre esta página en Safari (otros navegadores no pueden instalarla), toca el botón Compartir abajo y elige \"Añadir a pantalla de inicio\". Tandu se abrirá como una app normal, a pantalla completa y lista para usar sin conexión."
    ),
    menu = Menu(
      open = "Menú",
      feedback = "Enviar comentarios",
      language = "Idioma",
      readAloud = "Leer en voz alta"
    ),
    mode = Mode(
      choose = "¿Cómo queréis jugar?",
      inApp = "Jugar en la app",
      offline = "Jugar sin conexión",
      lichess = "Jugar online",
      external = "Abrir online",
      p2p = "Jugar en dos dispositivos",
      experimentalBadge = "Experimental",
      experimentalWarning = "Este modo es experimental y puede no conectarse de forma fiable."
    ),
    printable = Printable(
      print = "Imprimir",
      blackAndWhite = "Blanco y negro",
      blackAndWhiteHint = "También para todo lo demás que imprimas",
      level = "Nivel",
      changeSettings = "Cambiar los ajustes",
      ownSettings = "Tus propios ajustes",
      pages = "Páginas",
      custom = "Personalizado",
      answers = "Soluciones",
      enlarge = "Ampliar la vista previa",
      code = "Código",
      codeEdit = "Escribe el código de una página impresa para imprimir las mismas páginas",
      codeInvalid = "Un código tiene 4 letras o cifras, por ejemplo 7K2Q.",
      pageOf = (i, n) => s"Página $i de $n",
      howToPlay = "Cómo se juega",
      newPages = "Páginas nuevas",
      bookCode = "Código del libro",
      bookCodeHint = "“Páginas nuevas” da al libro entero páginas nuevas y un código, en la portada. Para imprimir las mismas páginas otra vez, escribe aquí ese código."
    ),
    timer = Timer(
      name = "Cronómetro",
      description = "Elige una duración y haz cuenta atrás con un pitido al final",
      start = "Empezar",
      pause = "Pausa",
      restart = "Reiniciar"
    ),
    paint = Paint(
      name = "Pintar",
      description = "Dibuja con el dedo: elige un color y adelante",
      clear = "Borrar"
    ),
    offline = Offline(
      materials = Materials(
        paperPen = "papel + bolígrafo",
        printer = "impresora",
        scissors = "tijeras",
        laminatorOptional = "plastificadora (opcional, para reutilizar)",
        deck52 = "baraja de 52 cartas",
        chessBoard = "tablero de ajedrez + piezas",
        checkersBoard = "tablero de damas + fichas",
        board = "una superficie plana",
        none = "nada — solo imaginación"
      ),
      battleships = BattleshipsOff(
        printTitle = "Hundir la flota — tableros para dos",
        ownLabel = "Mi flota",
        enemyLabel = "Aguas enemigas",
        rules = Rules("Cómo se juega", List(
          "Dibuja tu flota en secreto en \"Mi flota\" (sáltate este paso si los barcos ya están colocados). Los barcos van en horizontal o vertical y no pueden tocarse, ni siquiera en diagonal.",
          "Por turnos decid coordenadas (letra + número). Marca tocados con × y aguas con · en \"Aguas enemigas\".",
          "Al tocar di \"tocado\"; cuando cae el barco entero di \"hundido\".",
          "Gana quien hunda primero toda la flota enemiga."
        )),
        modeAsk = "¿Cómo queréis jugar a hundir la flota?",
        sheetRule = "Los barcos van en horizontal o en vertical y no se tocan, ni por las esquinas. Por turnos, di una casilla, por ejemplo B3.",
        form = BattleshipsForm("Tablero", "Barcos", "Barcos ya colocados", "colocados", "Nueva colocación", "Fácil", "Medio", "Difícil")
      ),
      memory = MemoryOff(
        printTitle = "Memoria — recorta las cartas",
        cutHint = "Imprime la hoja, recorta por las líneas, baraja boca abajo y juega.",
        rules = Rules("Cómo se juega", List(
          "Baraja las cartas y colócalas boca abajo en cuadrícula.",
          "Por turnos. Da la vuelta a dos cartas: si son iguales, te las quedas y vuelves a jugar; si no, dales la vuelta.",
          "Gana quien tenga más parejas cuando la mesa quede vacía."
        )),
        form = MemoryForm("Parejas", "Reverso", "Nuevas cartas", "Memoria — reverso de las cartas", "Imprime a doble cara, volteando por el borde largo.")
      ),
      hangman = HangmanOff(
        keeperTitle = "Palabra para quien tiene el teléfono",
        keeperHint = "Tienes el teléfono, miras la palabra y la ocultas. Los demás adivinan letras y dibujáis al ahorcado en papel.",
        reveal = "Mostrar palabra",
        hide = "Ocultar palabra",
        tap = "Toca para mostrar",
        categorySetting = "Categoría",
        categoryAny = "Cualquier palabra",
        categoryAnimals = "Animales",
        categoryFoods = "Comidas",
        categoryCountries = "Países",
        drawHint = "Por cada letra fallada, dibuja una parte del ahorcado.",
        rules = Rules("Cómo se juega", List(
          "Alguien piensa una palabra (o la sortea el teléfono) y dibuja rayas en papel — una por letra.",
          "Los demás van diciendo letras. Las acertadas se escriben en las rayas; las falladas se apuntan al lado.",
          "Cada fallo añade una parte al dibujo.",
          "Ganas si completas la palabra antes de terminar el dibujo; pierdes si el dibujo se completa."
        )),
        gallowsTitle = "Cómo dibujar la horca"
      ),
      chess = ChessOff(
        rules = Rules("Cómo se juega", List(
          "Dos jugadores. Blancas mueven primero; se alterna una jugada por turno.",
          "Ganas dando jaque mate al rey rival.",
          "Un rey atacado está en jaque — la próxima jugada debe salir del jaque.",
          "Sin jugadas legales y sin estar en jaque: tablas (ahogado)."
        )),
        pieces = Rules("Cómo se mueven", List(
          "Peón: uno hacia adelante; dos desde su casilla inicial. Captura en diagonal una casilla.",
          "Caballo: en L — dos y uno, salta sobre otras piezas.",
          "Alfil: cualquier número de casillas en diagonal.",
          "Torre: cualquier número en línea recta.",
          "Dama: cualquier número en cualquier dirección.",
          "Rey: una casilla en cualquier dirección."
        )),
        specials = Rules("Movimientos especiales", List(
          "Enroque: el rey se mueve dos casillas hacia una torre y la torre salta al otro lado. Si ninguno se ha movido, no hay piezas en medio y el rey no cruza por jaque.",
          "Al paso: un peón que acaba de avanzar dos casillas puede ser capturado por el peón rival contiguo — solo en la jugada siguiente.",
          "Coronación: un peón que llega al fondo se convierte en dama (o torre/alfil/caballo)."
        )),
        printTitle = "Ajedrez — cómo se mueven las piezas",
        lichessLabel = "Abrir Lichess"
      ),
      ticTacToe = TicTacToeOff(
        rules = Rules("Cómo se juega", List(
          "Dibujad una cuadrícula 3×3 en papel.",
          "Por turnos marcad X o O en una casilla vacía.",
          "El primero que haga tres en raya — horizontal, vertical o diagonal — gana."
        )),
        gomokuTipTitle = "¿Lo dominas?",
        gomokuTip = "Prueba gomoku: cuadrícula mayor, cinco en raya. La misma idea, mucho más interesante."
      ),
      fourInARow = FourInARowOff(
        rules = Rules("Cómo se juega", List(
          "Usad un tablero impreso o dibujad una cuadrícula de 7 casillas de ancho y 6 de alto.",
          "Por turnos elegid una columna. Vuestra marca (X u O) va en la casilla libre más baja de esa columna, como si cayera al fondo.",
          "El primero que haga cuatro en raya — horizontal, vertical o diagonal — gana.",
          "Si se llena la cuadrícula sin cuatro en raya, es empate."
        ))
      ),
      solitaire = SolitaireOff(
        rules = Rules("Klondike — cómo se juega", List(
          "Reparte siete columnas: 1, 2, 3, 4, 5, 6, 7 cartas. La carta superior boca arriba.",
          "Las restantes son el mazo; gira una (o tres) al descarte.",
          "Construye en las columnas hacia abajo y alternando colores. Mueve secuencias enteras. Una columna vacía acepta un rey.",
          "Construye los cimientos por palo, del as al rey. Ganas cuando los cuatro están completos."
        )),
        setupExample = "Disposición inicial"
      ),
      categories = CategoriesOff(
        printTitle = "Categorías — hoja de juego",
        categoriesLabel = "Categoría",
        scoresLabel = "Puntos",
        totalLabel = "Total",
        curatedNote = "Una letra por columna. Rellenad una palabra por categoría que empiece por esa letra.",
        rules = Rules("Cómo se juega", List(
          "En cada ronda, pulsad Nueva ronda abajo para sacar una letra. Cada uno la escribe arriba de la siguiente columna vacía.",
          "Poned un temporizador (unos 3 minutos). Cada uno intenta escribir una palabra por categoría que empiece por esa letra.",
          "Al acabar el tiempo, comparad: un punto por respuesta única; si dos jugadores pusieron la misma palabra, ninguno puntúa.",
          "Jugad todas las columnas. Sumad los puntos en la fila Total; gana quien sume más."
        )),
        form = CategoriesForm("Categorías", "Básicas", "Variadas", "Rondas", "Otras categorías")
      ),
      checkers = CheckersOff(
        rules = Rules("Cómo se juega", List(
          "Cada jugador tiene 12 fichas en las casillas oscuras de las tres filas traseras.",
          "Movéis en diagonal hacia adelante a una casilla oscura vacía. Capturáis saltando a un rival adyacente y cayendo en la casilla siguiente.",
          "Si hay captura disponible es obligatoria; los saltos múltiples siguen en el mismo turno.",
          "Al llegar al fondo, la ficha se corona — puede moverse y capturar en ambos sentidos.",
          "Ganáis al capturar todas las fichas o bloquear los movimientos del rival."
        )),
        lichessLabel = "Abrir lidraughts"
      ),
      sudoku = SudokuOff(
        printTitle = "Sudoku",
        sheetHint = "Imprime la hoja, coge un lápiz y a resolver. Activa Soluciones para añadirlas al final.",
        form = SudokuForm(
          size = "Tamaño",
          symbols = "Símbolos",
          symbolsShapes = "Formas",
          symbolsDigits = "Números",
          level = "Dificultad",
          perPage = "Enigmas por página"
        ),
        rules = Rules("Cómo jugar", List(
          "Rellena la cuadrícula de modo que cada fila, cada columna y cada caja 3×3 contenga los dígitos del 1 al 9 exactamente una vez.",
          "Los números dados no cambian. Usa pequeñas anotaciones para los candidatos.",
          "Trabaja por eliminación: si una casilla solo admite un dígito, ese es la respuesta."
        ))
      ),
      maze = MazeOff(
        printTitle = "Laberintos — ayuda al ratón a encontrar el queso",
        sheetHint = "Imprime la hoja y dibuja con lápiz un camino del ratón al queso. Hay un solo camino en cada laberinto.",
        form = MazeForm(
          size = "Tamaño",
          loops = "Bucles",
          loopsOff = "Ninguno",
          loopsFew = "Algunos",
          loopsMany = "Muchos",
          perPage = "Laberintos por página",
          style = "Estilo",
          styleWinding = "Sinuoso",
          styleBalanced = "Equilibrado",
          styleBranchy = "Ramificado",
          shapes = "Formas",
          shapeAll = "Todas",
          shapeSquare = "Cuadrado",
          shapeCircle = "Círculo",
          shapeHex = "Hexágono"
        ),
        rules = Rules("Cómo jugar", List(
          "Empieza en el ratón 🐭 y encuentra el camino hasta el queso 🧀.",
          "No puedes cruzar las paredes — sigue solo los pasillos abiertos.",
          "¿Sin salida? Retrocede y prueba otro camino."
        ))
      ),
      dotToDot = DotToDotOff(
        printTitle = "Une los puntos — del 1 hasta el final",
        sheetHint = "Imprime la hoja y une los puntos con un lápiz, empezando por el 1. Al final, une el último punto con el 1 para terminar el dibujo.",
        rules = Rules("Cómo jugar", List(
          "Busca el punto número 1 y traza una línea hasta el 2, luego el 3, y así sucesivamente.",
          "Cuando llegues al último punto, únelo con el punto 1.",
          "Aparecerá un dibujo — ¡coloréalo si quieres!"
        ))
      ),
      wordSearch = WordSearchOff(
        printTitle = "Sopa de letras — encuentra las palabras",
        sheetHint = "Imprime la hoja y rodea cada palabra que encuentres. La lista está debajo de la cuadrícula.",
        wordsLabel = "Encuentra estas palabras",
        form = WordSearchForm(
          perPage = "Sopas por página",
          size = "Tamaño",
          words = "Palabras",
          directions = "Direcciones",
          diagonal = "Diagonal",
          backwards = "Al revés"
        ),
        rules = Rules("Cómo jugar", List(
          "Cada palabra de la lista está escondida en la cuadrícula de letras.",
          "Las palabras van en línea recta — en horizontal, vertical o diagonal, a veces al revés.",
          "Rodea cada palabra que encuentres y táchala de la lista."
        ))
      ),
      guideRobot = GuideRobotOff(
        printTitle = "Guía al robot",
        sheetHint = "Imprime la hoja. Escribe las órdenes que llevan al robot a la meta, o sigue un programa y marca dónde se para el robot.",
        writeLabel = "Escribe el programa",
        form = GuideRobotForm(
          tasks = "Tareas",
          taskWrite = "Escribe el programa",
          taskStop = "¿Dónde se para?",
          perPage = "Tableros por página",
          size = "Tamaño",
          commands = "Órdenes",
          arrows = "Flechas",
          turns = "Giros",
          walls = "Muros",
          star = "Recoge antes una ⭐",
          length = "Longitud del programa",
          keyForward = "avanzar",
          keyLeft = "girar a la izquierda",
          keyRight = "girar a la derecha",
          stopLabel = "Marca dónde se para el robot"
        ),
        rules = Rules("Cómo jugar", List(
          "El robot 🤖 empieza en la cuadrícula. Cada tablero muestra qué órdenes usar.",
          "Flechas (↑ ↓ ← →): una casilla por flecha.",
          "Giros: ↑ avanzar, ↺ girar a la izquierda, ↻ girar a la derecha. La flechita muestra hacia dónde mira el robot.",
          "Escribe el programa: lleva al robot a la meta 🏁, pasando antes por la estrella ⭐ si la hay. Los muros 🧱 cierran el paso.",
          "¿Dónde se para? Sigue el programa impreso y marca la casilla donde se para el robot."
        ))
      ),
      seekAndFind = SeekAndFindOff(
        printTitle = "Busca y encuentra — encuentra y rodea",
        countPrintTitle = "Busca y encuentra — cuenta y rodea",
        sheetHint = "Imprime una hoja y rodea todos los dibujos de la lista — o cuéntalos y rodea los números correctos.",
        findLabel = "Busca y rodea:",
        countLabel = "Cuenta cada dibujo y rodea el número correcto:",
        countSheetName = "Contar",
        form = SeekAndFindForm(
          task = "Tarea",
          taskFind = "Busca y rodea",
          taskCount = "Cuenta",
          theme = "Tema",
          themeAll = "Todos",
          kinds = "Tipos de dibujos",
          perKind = "Cuántos de cada uno",
          extras = "Otros dibujos",
          layout = "Disposición",
          tidy = "Ordenada",
          mixed = "Mixta",
          wild = "Alocada",
          lookAlikes = "Dibujos parecidos",
          showCounts = "Mostrar cuántos hay que encontrar",
          answer = "Respuesta",
          answerCircle = "Rodea un número",
          answerWrite = "Escribe el número",
          countWriteTitle = "Busca y encuentra — cuenta y escribe",
          countWriteLabel = "Cuenta cada dibujo y escribe el número en su casilla:"
        ),
        rules = Rules("Cómo jugar", List(
          "Mira la lista en la parte de arriba de la hoja.",
          "Encuentra cada dibujo de la lista en la escena y rodéalo.",
          "En la hoja de contar, cuenta cada tipo de dibujo y rodea el número correcto a su lado."
        ))
      )
    ),
    ticTacToe = TicTacToe(
      name = "Tres en raya",
      description = "El clásico 3 en línea o Gomoku 5 en línea.",
      turn = "Turno",
      wins = "¡gana!",
      chooseVariant = "Elige el juego",
      changeVariant = "Cambiar juego",
      classic = TttVariant("Clásico", "Tablero 3×3, 3 en línea. Rápido y sencillo."),
      gomoku = TttVariant("Gomoku", "Tablero 10×10, 5 en línea. Estrategia más difícil."),
      form = TttForm("Juego", "Tres en raya (3×3)", "Gomoku (cinco en línea)", "Tableros por página", "Tablero", counted("tablero", "tableros"))
    ),
    rollAndDraw = RollAndDraw(
      name = "Tira y dibuja",
      theme = "Tema",
      roll = "Tirada",
      note = "Tira el dado una vez por cada fila y dibuja la parte con el mismo número. ¡Luego tira otra vez para la fila siguiente!",
      newChart = "Tablas nuevas",
      rows = RollRows("Cuerpo", "Ojos", "Boca", "Brazos", "Piernas", "Arriba"),
      monster = RollTheme("Monstruo", "Tira un monstruo", "Dibuja aquí tu monstruo", "Mi monstruo se llama"),
      robot = RollTheme("Robot", "Tira un robot", "Dibuja aquí tu robot", "Mi robot se llama"),
      alien = RollTheme("Extraterrestre", "Tira un extraterrestre", "Dibuja aquí tu extraterrestre", "Mi extraterrestre se llama"),
      rules = Rules("Cómo se juega", List(
        "Necesitas un dado, un lápiz y ceras. Cada niño recibe una hoja.",
        "Tira el dado para la primera fila, el cuerpo. Busca la columna con el mismo número de puntos y dibuja ese cuerpo en el marco grande.",
        "Tira otra vez para cada fila siguiente y añade esa parte a tu dibujo.",
        "Las formas grises de rayas solo muestran dónde se une una parte al cuerpo. No las dibujes.",
        "Al final, colorea tu criatura y ponle un nombre."
      ))
    ),
    dotsAndBoxes = DotsAndBoxes(
      name = "Puntos y cajas",
      note = "Por turnos, une dos puntos vecinos. Si cierras una caja, escribe tu inicial dentro y vuelve a jugar. Gana quien tenga más cajas.",
      rules = Rules("Cómo se juega", List(
        "Cada jugador necesita un bolígrafo (mejor de colores distintos). 2 jugadores.",
        "Por turnos, dibuja una línea entre dos puntos vecinos, en horizontal o en vertical (no en diagonal).",
        "Si tu línea cierra el cuarto lado de una caja, escribe tu inicial dentro y dibuja otra línea.",
        "Cuando todas las cajas estén cerradas, contadlas. Gana quien tenga más."
      ))
    ),
    paperSoccer = PaperSoccer(
      name = "Fútbol de papel",
      field = "Campo",
      note = "Traza una línea hasta un punto vecino (también en diagonal). Nunca sobre otra línea ni a lo largo del borde. Si el balón para en un punto usado o en el borde, vuelve a mover. Marca en la otra portería. Sin movimiento, pierdes.",
      rules = Rules("Cómo se juega", List(
        "El balón sale del punto grande. Muévelo un punto en cualquiera de las 8 direcciones.",
        "No traces sobre una línea que ya existe ni a lo largo del borde.",
        "Si el balón para en un punto que ya tiene una línea, o en el borde, vuelve a mover.",
        "Marca en la portería del otro jugador. Si no puedes mover, pierdes."
      ))
    ),
    fourInARow = FourInARow(
      name = "Cuatro en raya",
      description = "Deja caer fichas y alinea cuatro antes que tu rival.",
      turn = "Turno",
      wins = "¡gana!",
      chooseOpponent = "¿Contra quién juegas?",
      changeOpponent = "Cambiar rival",
      friend = TttVariant("Dos jugadores", "Turnaos en un mismo dispositivo."),
      computer = TttVariant("Contra el ordenador", "Juega solo contra el ordenador."),
      you = "Tú",
      thinking = "El ordenador está pensando…",
      computerWins = "¡Gana el ordenador!"
    ),
    battleships = Battleships(
      name = "Hundir la flota",
      description = "Hunde la flota del otro jugador en una cuadrícula 10×10.",
      yourTurn = "Tu turno",
      fireAt = "Toca una casilla del tablero enemigo para disparar.",
      hit = "¡Tocado!",
      miss = "Agua.",
      sunk = "¡Barco hundido!",
      allSunk = "¡Flota destruida!",
      showMyBoard = "Mostrar mi tablero",
      hideMyBoard = "Ocultar mi tablero",
      enemyBoard = "Aguas enemigas",
      endTurn = "Fin del turno",
      p2p = BattleshipsP2P(
        title = "Jugar en dos dispositivos",
        intro = "Conecta dos teléfonos para jugar con tableros ocultos. Un dispositivo crea la partida y el otro se une con el mismo código.",
        create = "Crear partida",
        join = "Unirse",
        connect = "Conectar",
        shareCode = "Comparte este código con el otro dispositivo",
        enterCode = "Introduce el código del otro dispositivo",
        waiting = "Esperando al otro dispositivo…",
        yourTurn = "Tu turno",
        opponentTurn = "Turno del rival",
        waitingShot = "Esperando su disparo…",
        waitingResolve = "Esperando el resultado…",
        youWin = "¡Ganaste!",
        youLose = "Perdiste."
      )
    ),
    wordAssociation = WordAssociation(
      name = "Asociación de palabras",
      description = "Di la primera palabra que se te ocurra.",
      hint = "Por turnos. Cada jugador dice la primera palabra que le sugiere la anterior.",
      nextWord = "Nueva palabra"
    ),
    categoriesGame = Categories(
      name = "Categorías",
      description = "Nombra cosas de una categoría, todas empezando por una letra dada.",
      hint = "Por turnos. Quien dude o repita pierde la ronda.",
      next = "Nueva ronda",
      startingWith = "que empiezan por la letra"
    ),
    solitaire = Solitaire(
      name = "Solitario",
      description = "El clásico juego de cartas para uno.",
      undo = "Deshacer",
      newGame = "Nueva partida"
    ),
    memory = Memory(
      name = "Memoria",
      description = "Encuentra las parejas. Por turnos.",
      turn = "Turno",
      wins = "¡gana!",
      chooseVariant = "Elige el tamaño",
      changeVariant = "Cambiar tamaño",
      easy = MemoryVariant("Fácil", "6 parejas — calentamiento rápido."),
      medium = MemoryVariant("Medio", "8 parejas — partida de verdad."),
      hard = MemoryVariant("Difícil", "12 parejas — para ojos atentos.")
    ),
    hangman = Hangman(
      name = "Ahorcado",
      description = "Adivina la palabra, letra a letra.",
      livesLeft = "Vidas:",
      newWord = "Nueva palabra",
      youWon = "¡Acertaste!",
      youLost = "Sin intentos."
    ),
    checkers = Checkers(
      name = "Damas",
      description = "Captura todas las piezas del otro jugador o bloquéalo.",
      turn = "Turno"
    ),
    chess = Chess(
      name = "Ajedrez",
      description = "El clásico juego de estrategia.",
      turn = "Turno",
      check = "¡Jaque!"
    ),
    twentyQuestions = TwentyQuestions(
      name = "20 preguntas",
      description = "Alguien piensa una cosa. Los demás tienen 20 preguntas de sí/no para adivinar.",
      hint = "El que sabe: toca \"Mostrar\" para ver la palabra y vuelve a ocultarla. Toca \"¡Preguntado!\" en cada pregunta.",
      hidden = "🤫 oculto",
      reveal = "Mostrar",
      hide = "Ocultar",
      questionsLeft = "Preguntas restantes:",
      askedOne = "¡Preguntado!",
      undo = "−1",
      outOfQuestions = "¡Sin preguntas! Toca adivinar.",
      newWord = "Nueva palabra"
    ),
    storyBuilding = StoryBuilding(
      name = "Construir una historia",
      description = "Inventad una historia juntos, trozo a trozo.",
      hint = "Sin ayuda de la app — solo las reglas. Por turnos, a ver adónde llega la historia.",
      howTitle = "Cómo jugar",
      step1 = "Alguien empieza con un trozo — una palabra o una frase.",
      step2 = "Por turnos, cada cual añade otro trozo que continúa la historia.",
      step3 = "Intentad que tenga sentido. Reíd cuando no lo tenga.",
      variantsTitle = "Elegid la unidad",
      variantWord = "Una palabra cada uno — rápido, caótico, ideal para ratos cortos.",
      variantSentence = "Una frase cada uno — más lento, pero crece una historia más larga."
    ),
    lastLetter = LastLetter(
      name = "Última letra",
      description = "Cada palabra empieza con la última letra de la anterior.",
      hint = "Por turnos. Di una palabra que empiece con la última letra de la anterior. Sin repetir.",
      newLetter = "Nueva letra"
    ),
    wouldYouRather = WouldYouRather(
      name = "¿Esto o lo otro?",
      description = "Elige entre dos opciones disparatadas — y di por qué.",
      hint = "Leed las dos. Cada uno elige una y dice por qué. No hay respuesta incorrecta.",
      prefix = "¿Qué prefieres?",
      or = "o",
      next = "Otro dilema"
    ),
    dice = Dice(
      name = "Dados virtuales",
      description = "Tira los dados cuando hayas perdido los de verdad",
      roll = "Tirar",
      dice = "Dados",
      sides = "Caras",
      lastRolls = "Últimas tiradas",
      total = "Total"
    ),
    sudoku = Sudoku(
      name = "Sudoku",
      description = "Rellena la cuadrícula 9×9 con 1–9 en cada fila, columna y caja.",
      chooseVariant = "Elige dificultad",
      changeVariant = "Cambiar dificultad",
      newGame = "Nueva partida",
      undo = "Deshacer",
      pencil = "Lápiz",
      assist = "Ayuda",
      emoji4 = SudokuVariant("Dibujos 4×4", "Cuatro dibujos — perfecto para peques."),
      emoji6 = SudokuVariant("Dibujos 6×6", "Seis dibujos — un paso más."),
      easy = SudokuVariant("Fácil", "Más pistas — un buen comienzo."),
      medium = SudokuVariant("Medio", "Menos pistas — un reto real."),
      hard = SudokuVariant("Difícil", "Pocas pistas — para expertos.")
    ),
    minesweeper = Minesweeper(
      name = "Buscaminas",
      description = "Despeja el tablero sin pisar una mina.",
      chooseVariant = "Elige tamaño",
      changeVariant = "Cambiar tamaño",
      newGame = "Nueva partida",
      playing = "Cuidado dónde pisas…",
      youWon = "¡Despejado!",
      youLost = "¡Bum!",
      revealMode = "Descubrir",
      flagMode = "Bandera",
      easy = MinesweeperVariant("Fácil", "9×9 con 10 minas."),
      medium = MinesweeperVariant("Medio", "12×12 con 25 minas."),
      hard = MinesweeperVariant("Difícil", "16×12 con 40 minas.")
    ),
    dotToDot = DotToDot(
      name = "Une los puntos",
      description = "Une los puntos numerados para descubrir un dibujo.",
      instruction = "Toca los puntos en orden, empezando por el 1 — verás aparecer el dibujo.",
      won = "¡Has descubierto el dibujo! ✨",
      newGame = "Nuevo dibujo",
      form = DotForm(
        dots = "Puntos",
        upTo15 = "Hasta 15",
        upTo30 = "Hasta 30",
        upTo45 = "Hasta 45",
        scene = "Escena",
        themes = DotThemes(
          sea = "Bajo el mar",
          farm = "En la granja",
          forest = "En el bosque",
          jungle = "En la selva",
          space = "En el espacio",
          garden = "En el jardín",
          town = "En la ciudad",
          sky = "En el cielo",
          winter = "Invierno",
          dinosaurs = "Dinosaurios"
        ),
        perPage = "Dibujos por página",
        presetEasy = "Fácil",
        presetMedium = "Medio",
        presetHard = "Difícil",
        newSheet = "Hoja nueva"
      )
    ),
    letterTracing = LetterTracing(
      name = "Caligrafía",
      description = "Repasa letras y números.",
      instruction = "Repasa la forma gris con el dedo.",
      previous = "Anterior",
      next = "Siguiente",
      upper = "Mayúsculas",
      lower = "Minúsculas",
      numbers = "Números",
      random = "Al azar",
      printTitle = "Caligrafía — hoja",
      form = TraceForm(
        what = "Qué escribir",
        ownText = "Texto propio",
        text = "Texto",
        placeholder = "p. ej. A-, m-p, Ola",
        pairs = "Parejas (Aa)",
        pictureWords = "Palabras con dibujo",
        guide = "Guía",
        trace = "Repasar",
        fade = "Cada vez menos",
        write = "Escribir",
        size = "Tamaño",
        big = "Grande",
        medium = "Mediano",
        small = "Pequeño",
        cols2 = "2 columnas",
        random = "Orden aleatorio",
        presetEasy = "Fácil",
        presetMedium = "Medio",
        presetHard = "Difícil",
        newSheet = "Hoja nueva"
      )
    ),
    seekAndFind = SeekAndFind(
      name = "Busca y encuentra",
      description = "Descubre los dibujos escondidos en una escena llena de cosas.",
      seekMode = "Encuéntralos todos",
      seekModeDesc = "Toca cada dibujo de la lista.",
      countMode = "¿Cuántos hay?",
      countModeDesc = "Cuenta los dibujos y elige el número.",
      instruction = "Busca y toca todos los dibujos de la lista de arriba.",
      countInstruction = "Cuenta con atención y luego toca el número correcto.",
      howMany = "¿Cuántos {} hay?",
      won = "¡Los encontraste todos! 👀",
      countWon = "¡Correcto! 🎉",
      newGame = "Nueva escena",
      easy = "Fácil",
      medium = "Medio",
      hard = "Difícil"
    ),
    maze = Maze(
      name = "Laberinto",
      description = "Ayuda al ratón a encontrar el queso.",
      instruction = "Desliza o arrastra para llevar al ratón hasta el queso — las flechas también funcionan.",
      won = "¡Encontraste el queso! 🧀",
      clearPath = "Borrar camino",
      newGame = "Nuevo laberinto",
      easy = MazeVariant("Fácil", "10×10 con bucles suaves."),
      medium = MazeVariant("Medio", "16×16, un solo camino."),
      hard = MazeVariant("Difícil", "24×24, un verdadero laberinto.")
    ),
    wordSearch = WordSearch(
      name = "Sopa de letras",
      description = "Encuentra las palabras escondidas en la cuadrícula.",
      instruction = "Arrastra por las letras para marcar una palabra — horizontal, vertical o diagonal.",
      foundLabel = "Encontradas",
      won = "¡Las encontraste todas! 🔍",
      newGame = "Nueva sopa",
      easy = WordSearchVariant("Fácil", "8×8, 6 palabras, horizontal y vertical."),
      medium = WordSearchVariant("Medio", "11×11, 8 palabras, con diagonales."),
      hard = WordSearchVariant("Difícil", "13×13, 10 palabras, en todas direcciones.")
    ),
    guideRobot = GuideRobot(
      name = "Guía al robot",
      description = "Programa las flechas para llevar al robot a la meta.",
      instruction = "Toca las flechas para crear un camino y pulsa Marcha para enviar al robot.",
      instructionTurns = "Toca avanzar y los botones de giro para dirigir al robot, y pulsa Marcha.",
      programLabel = "Tu programa",
      emptyProgram = "Toca las flechas de abajo para añadir pasos.",
      run = "Marcha ▶",
      undo = "Deshacer",
      clear = "Borrar",
      starHint = "Pasa por la estrella ⭐ antes de llegar a la meta 🏁.",
      won = "¡El robot llegó! 🤖",
      crashed = "¡Pum! El robot chocó con un muro. Inténtalo de nuevo.",
      missed = "El robot no llegó a la meta. Inténtalo de nuevo.",
      missedStar = "¡Recoge la estrella ⭐ primero! Inténtalo de nuevo.",
      tryAgain = "Inténtalo de nuevo",
      newGame = "Nuevo reto",
      easy = GuideRobotVariant("Fácil", "5×5, camino libre a la meta."),
      medium = GuideRobotVariant("Medio", "6×6 con muros que esquivar."),
      hard = GuideRobotVariant("Difícil", "6×6 — coge la estrella y luego la meta.")
    ),
    wordBuilder = WordBuilder(
      name = "Lee y deletrea",
      description = "Forma palabras y elige la imagen que corresponde.",
      easy = WordBuilderLevel("Fácil", "Palabras cortas, sin letras extra."),
      medium = WordBuilderLevel("Medio", "Palabras más largas, algunas letras extra."),
      hard = WordBuilderLevel("Difícil", "Palabras largas con letras extra."),
      correct = "¡Muy bien!",
      nextWord = "Siguiente palabra",
      skip = "Saltar",
      printTitle = "Lee y deletrea — hoja",
      form = WordForm(
        types = "Tipos de página",
        words = "Palabras",
        short = "Cortas",
        medium = "Medianas",
        long = "Largas",
        caps = "Mayúsculas",
        mix = "Mezclar tipos en una página",
        newSheet = "Palabras nuevas",
        spell = WordPageText("Escribe la palabra", "Usa las letras para escribir la palabra del dibujo."),
        missing = WordPageText("Letras que faltan", "Escribe las letras que faltan. Las letras que necesitas están debajo de cada palabra."),
        read = WordPageText("Lee y rodea", "Lee la palabra. Rodea su dibujo."),
        matchUp = WordPageText("Une", "Une con una línea cada palabra con su dibujo."),
        secret = WordPageText("Palabra secreta", "Escribe la primera letra de cada dibujo. Dibuja la palabra que sale."),
        cross = WordPageText("Crucigrama de dibujos", "Escribe el nombre de cada dibujo en la cuadrícula. → horizontal, ↓ vertical."),
        draw = "dibújalo"
      )
    ),
    mathPractice = MathPractice(
      name = "Práctica de matemáticas",
      description = "Contar, comparar, sumar y restar.",
      easy   = MathPracticeLevel("Fácil",   "Contar y comparar con imágenes, hasta 10."),
      medium = MathPracticeLevel("Medio",   "Sumar y restar hasta 10."),
      hard   = MathPracticeLevel("Difícil", "Hasta 20 con número que falta."),
      howMany = "¿Cuántos?",
      pickGroup = "Elige el grupo correcto",
      correct = "¡Muy bien!",
      nextProblem = "Siguiente",
      skip = "Saltar",
      printTitle = "Matemáticas — hoja",
      printHint = "Elige los tipos de página y los números, y luego imprime.",
      plus = "más",
      minus = "menos",
      equals = "es igual a",
      whatNumber = "qué número",
      compare = "es mayor o menor que",
      form = MathForm(
        types = "Tipos de página",
        numbers = "Números hasta",
        crossing = "Pasar la decena",
        pictures = "Dibujos",
        upTo = "Hasta",
        start = "SALIDA",
        newSheet = "Nuevos ejercicios",
        practice = MathPageText("Ejercicios", "Escribe los resultados."),
        word = MathPageText("Palabra secreta", "Resuelve cada cuenta. Busca el resultado en la clave y escribe su letra en la casilla."),
        pyramids = MathPageText("Pirámides de números", "Cada ladrillo es la suma de los dos de abajo. Completa los ladrillos vacíos."),
        path = MathPageText("Laberinto de cuentas", "Dibuja una línea de la SALIDA a la bandera. Solo puedes pasar por una puerta si su cuenta da el número del círculo."),
        pathPictures = "Dibuja una línea de la SALIDA a la bandera. Solo puedes pasar por una puerta si tiene tantas cosas como el número del círculo.",
        practicePictures = "Cuenta y escribe los resultados. Con un menos, primero tacha esa cantidad de cosas.",
        scales = MathPageText("Balanzas", "Los dos lados pesan lo mismo. Escribe el peso que falta.")
      )
    ),
    clock = Clock(
      name = "Reloj",
      description = "Aprende a leer la hora.",
      matchName = "Lee el reloj",
      matchDesc = "Relaciona analógico y digital, en cuartos de hora.",
      todName = "Parte del día",
      todDesc = "Nombra la parte del día según la hora.",
      formatLabel = "Reloj",
      format12 = "12 horas",
      format24 = "24 horas",
      whatTime = "¿Qué hora es?",
      pickClock = "Elige el reloj correcto",
      partOfDay = "¿Qué parte del día es?",
      morning = "Mañana",
      afternoon = "Tarde",
      evening = "Atardecer",
      night = "Noche",
      correct = "¡Muy bien!",
      next = "Siguiente",
      skip = "Saltar"
    ),
    reading = Reading(
      name = "Hora de leer",
      description = "Lee un clásico juntos.",
      hint = "A continuación encontrarás algunas inspiraciones.",
      search = "Buscar",
      freeEbook = "E-book",
      bandTots = "0–3 años",
      bandPicture = "3–6 años",
      bandChapter = "5–9 años",
      bandOlder = "8+ años"
    ),
    memoryChain = MemoryChain(
      name = "Tren de memoria",
      description = "Repite toda la lista y añade una cosa más.",
      hint = "Por turnos. Cada jugador repite en orden todo lo dicho y añade algo nuevo. Si rompes la cadena, quedas fuera.",
      newTheme = "Nuevo tema"
    ),
    iSpy = ISpy(
      name = "Veo veo",
      description = "Fíjate en algo cercano y da una pista.",
      hint = "Un juego de observación — mejor con cosas que todos podáis ver ahora.",
      howTitle = "Cómo se juega",
      step1 = "Un jugador elige en secreto algo que todos puedan ver.",
      step2 = "Da una sola pista, como «Veo algo rojo».",
      step3 = "Los demás adivinan en voz alta. Quien acierte primero elige lo siguiente.",
      tipsTitle = "Ideas de pistas",
      tip1 = "Por color, forma, tamaño o material.",
      tip2 = "O por la primera letra: «…algo que empieza por B»."
    ),
    workbook = Workbook(
      name = "Cuadernillo",
      bannerTitle = "Imprime un cuadernillo",
      bannerSubtitle = "Un cuadernillo de actividades nuevo cada vez: elige, imprime y a jugar.",
      noBooksYet = "Aún no hay cuadernillos. Crea uno: un cuadernillo nuevo en unos toques.",
      createBook = "Crear un cuadernillo",
      unnamedBook = "Sin nombre",
      deleteBook = "Eliminar el cuadernillo",
      deleteConfirmBody = "¿Eliminar «{}»? No se puede deshacer.",
      replaceWithPreset = "Reemplazar con una plantilla",
      age45 = "4–5 años",
      age67 = "6–7 años",
      age8plus = "8+ años",
      travel = "Para el viaje",
      mathBoost = "Refuerzo de mates",
      emptyPreset = "Vacío",
      coverPage = "Portada",
      namePlaceholder = "Nombre del cuadernillo",
      emojiLabel = "Dibujo del cuadernillo",
      printBook = "Imprimir el cuadernillo",
      printingBook = "Preparando…",
      addPages = "Añadir páginas",
      empty = "Elige una plantilla o añade páginas.",
      previewLabel = "Vista previa",
      fewer = "Menos",
      more = "Más",
      paperName = "Hoja",
      paperBlank = "En blanco",
      paperLined = "Rayada",
      paperSquared = "Cuadriculada",
      paperHandwriting = "Pautada",
      paperKind = "Tipo",
      paperSize = "Tamaño",
      paperSmall = "Pequeño",
      paperMedium = "Mediano",
      paperLarge = "Grande",
      paperDescription = "Hojas en blanco, rayadas, cuadriculadas y pautadas para imprimir.",
      reorder = "Reordenar",
      share = "Compartir",
      shareCopied = "¡Enlace copiado!",
      shareManual = "No se pudo copiar automáticamente; copia este enlace:",
      saveFailed = "No se pudo guardar: el almacenamiento del navegador puede estar lleno o bloqueado. Quizá no se conserven los cambios recientes.",
      exportBooks = "Exportar todo",
      importBooks = "Importar",
      importFailed = "Ese archivo no es una exportación de cuadernillos."
    ),
    catalog = Catalog(
      title = "Catálogo de impresión",
      intro = "Todo lo que Tandu puede imprimir. Toca una página para abrirla.",
      printTitle = "¿Qué te gustaría imprimir?",
      printCatalog = "Imprimir el catálogo",
      printCatalogText = "Todas las páginas de ejemplo, 9 en cada hoja A4, cada una con su número. Elige con tu hijo en papel y luego busca aquí el número.",
      open = "Abrir",
      addToWorkbook = "Añadir al cuadernillo",
      newBook = "Cuadernillo nuevo",
      openBook = "Abrir el cuadernillo",
      noBook = "Aún no hay cuadernillo",
      chooseBook = "Elegir un cuadernillo",
      changeBook = "Cambiar de cuadernillo",
      addTo = "Añadir a «{}»",
      addToNewBook = "Añadir a un cuadernillo nuevo",
      showBook = "Ver las hojas del cuadernillo",
      inBook = "en el cuadernillo",
      remove = "Quitar",
      bookEmpty = "Este cuadernillo aún no tiene hojas. Abre una página del catálogo y toca «Añadir al cuadernillo».",
      sheetCount = counted("hoja", "hojas"),
      pageCount = counted("página", "páginas"),
      homeDesc = "Todas las hojas para imprimir en una página: deja que tu hijo elija.",
      countCircle = "Cuenta y rodea",
      countWrite = "Cuenta y escribe",
      numbers = "Números",
      filterAll = "Todo",
      worksheets = "Fichas",
      toPlay = "Para jugar"
    )
  )

  val fr: Strings = Strings(
    drawAndGuess = DrawAndGuess(
      name = "Dessiner c'est gagné",
      description = "Dessine le mot secret et laisse les autres deviner.",
      handoff = "Passe l'appareil à l'artiste — lui seul peut regarder !",
      showWord = "Voir mon mot",
      yourWordIs = "Ton mot secret :",
      secretHint = "Ne le dis pas — dessine-le !",
      startDrawing = "Commencer à dessiner",
      peek = "Jeter un œil",
      guessed = "Trouvé ! 🎉",
      giveUp = "Montrer le mot",
      theWordWas = "Le mot était :",
      nextRound = "Artiste suivant"
    ),
    jigsaw = Jigsaw(
      name = "Puzzle",
      description = "Assemble les pièces pour reconstituer l'image.",
      instruction = "Fais glisser les pièces sur le plateau pour compléter l'image.",
      newPicture = "Nouvelle image",
      shuffle = "Mélanger",
      peek = "Aperçu",
      photo = "Ta photo",
      won = "Bravo ! 🎉",
      easy = JigsawVariant("Facile", "9 pièces — un début tout doux."),
      medium = JigsawVariant("Moyen", "16 pièces — un vrai puzzle."),
      hard = JigsawVariant("Difficile", "25 pièces — pour les patients.")
    ),
    freezeDance = FreezeDance(
      name = "Danse statue",
      description = "Danse sur la musique — et fige-toi quand elle s'arrête !",
      instruction = "Appuie sur Démarrer et danse. Quand la musique s'arrête, fige-toi ! Le dernier qui bouge passe son tour.",
      start = "Lancer la musique ▶",
      stop = "Arrêter",
      danceCue = "Danse ! 🕺",
      freezeCue = "Statue ! 🧊",
      srcSynth = "Intégrée",
      srcSongs = "Chansons",
      synthHint = "Un air joyeux et différent à chaque fois — sans réglage, fonctionne hors ligne.",
      songsHint = "Touche une chanson pour la charger — ou ajoute la tienne ci-dessous.",
      pasteLabel = "Ou colle un lien",
      linkPlaceholder = "Lien YouTube ou audio…",
      linkLoad = "Charger",
      linkInvalid = "Impossible de lire ce lien. Essaie un lien YouTube ou un lien .mp3 direct.",
      ytAdsNote = "Attention : YouTube peut afficher des publicités qui interrompent le jeu.",
      uploadLabel = "Ou utilise un fichier de cet appareil",
      uploadButton = "Choisir une chanson…",
      freeMusicLabel = "Pas de fichier ? Musique gratuite :",
      addOwn = "Utiliser un lien ou un fichier"
    ),
    hotPotato = HotPotato(
      name = "La patate chaude",
      description = "Fais-la passer vite — et ne te fais pas prendre avec quand la musique s'arrête !",
      instruction = "Faites passer la patate — n'importe quel petit objet mou — autour du cercle pendant que la musique joue. Elle s'arrête à un moment au hasard, et celui qui la tient à cet instant est pris. Touche Rejouer pour la manche suivante.",
      start = "Lancer la musique ▶",
      again = "Rejouer",
      stop = "Arrêter",
      passCue = "Fais-la passer ! 🥔",
      caughtCue = "Pris ! 💥"
    ),
    activeGames = ActiveGames(
      name = "Jeux de mouvement",
      description = "Des jeux classiques pour gigoter tout de suite — sans matériel, sans préparation.",
      lava = ActiveGameRules(
        name = "Le sol, c'est de la lave",
        blurb = "Quoi que tu fasses, ne touche pas le sol.",
        howTitle = "Comment jouer",
        steps = List(
          "Quelqu'un crie « le sol, c'est de la lave ! » — à partir de cette seconde, interdit de toucher le sol.",
          "Tout le monde se dépêche de lever les pieds : sur un canapé, un coussin, une chaise.",
          "Celui qui touche le sol est éliminé. Le dernier encore à l'abri gagne la manche."
        ),
        tipsTitle = "À ta façon",
        tips = List(
          "Mettez-vous d'accord d'abord : quels meubles sont sûrs et lesquels sont interdits.",
          "Disposez des coussins comme des pierres et traversez toute la pièce sans poser le pied par terre.",
          "Sécurité avant tout : écartez les coins pointus et ne grimpez sur rien qui puisse basculer."
        )
      ),
      tag = ActiveGameRules(
        name = "Le loup",
        blurb = "Un joueur est le loup et poursuit les autres.",
        howTitle = "Comment jouer",
        steps = List(
          "Choisissez qui est le loup — un petit décompte ou un « c'est pas moi ! » général tranche.",
          "Le loup poursuit les autres et essaie d'en toucher un.",
          "Celui qui est touché devient le nouveau loup. Fixez les limites du terrain avant de commencer."
        ),
        tipsTitle = "Variantes amusantes",
        tips = List(
          "Loup glacé : le joueur touché est figé jusqu'à ce qu'un camarade libre passe sous ses jambes.",
          "Loup chaîne : chaque joueur touché donne la main au loup, et la chaîne s'allonge.",
          "Loup ombre : au lieu de toucher, le loup marche sur ton ombre — idéal en plein soleil."
        )
      ),
      hideSeek = ActiveGameRules(
        name = "Cache-cache",
        blurb = "Un chercheur compte pendant que les autres se cachent.",
        howTitle = "Comment jouer",
        steps = List(
          "Un joueur est le chercheur : il se cache les yeux et compte jusqu'à vingt à voix haute.",
          "Les autres se cachent pendant le décompte.",
          "« Prêts ou pas, j'arrive ! » — le chercheur cherche jusqu'à trouver tout le monde."
        ),
        tipsTitle = "Variantes amusantes",
        tips = List(
          "Sardine : une seule personne se cache et tous les autres cherchent — quand tu la trouves, glisse-toi à côté en douce.",
          "Convenez où l'on a le droit de se cacher, pour que personne n'attende des heures dans un coin que personne ne fouille.",
          "Le dernier trouvé devient le prochain chercheur."
        )
      ),
      redLight = ActiveGameRules(
        name = "Un, deux, trois, soleil",
        blurb = "Avance en douce — et fige-toi à « soleil ».",
        howTitle = "Comment jouer",
        steps = List(
          "Un joueur est le meneur et se place au fond, dos tourné.",
          "Il dit « un, deux, trois… soleil ! » puis se retourne d'un coup ; pendant le décompte, les autres avancent.",
          "Celui qui bouge encore à « soleil » retourne au départ. Le premier à toucher le meneur gagne."
        ),
        tipsTitle = "À ta façon",
        tips = List(
          "Le meneur peut jouer avec le rythme — compter lentement, puis se retourner d'un coup pour piéger les pieds pressés.",
          "Essayez au ralenti, ou à cloche-pied, pour rire encore plus.",
          "Le mieux, c'est beaucoup d'espace dehors, mais un long couloir fait l'affaire."
        )
      )
    ),
    appTitle = "Tandu",
    tagline = "Votre temps ensemble",
    common = Common(
      back = "Retour",
      playAgain = "Rejouer",
      youWin = "Vous gagnez !",
      draw = "Égalité",
      player1 = "Joueur 1",
      player2 = "Joueur 2",
      confirm = "OK",
      close = "Fermer"
    ),
    home = Home(
      suggestActivity = "Proposer!",
      suggestAnother = "Une autre idée",
      spinning = "Tirage…",
      tools = "Outils",
      activities = "Activités",
      installApp = "Installer l'app"
    ),
    sides = Sides(
      play = "Jouer",
      print = "Imprimer",
      playDesc = "Des jeux et des idées à partager",
      printDesc = "Fiches et cahiers d'activités",
      alsoPrintable = "Aussi à imprimer",
      alsoPlayable = "Aussi à jouer",
      switchLabel = "Jouer ou imprimer"
    ),
    filters = Filters(
      games = "Jeux",
      move = "Bouger",
      learn = "Apprendre",
      solo = "Solo",
      two = "Deux",
      group = "3+",
      onTheGo = "En route",
      favourites = "Favoris",
      addToFavourites = "Ajouter aux favoris",
      removeFromFavourites = "Retirer des favoris",
      noFavouritesYet = "Touchez l'étoile sur une activité pour l'enregistrer comme favorite.",
      searchPlaceholder = "Rechercher une activité…",
      noMatches = "Aucune activité ne correspond à votre recherche.",
      hide = "Masquer l'activité",
      unhide = "Afficher l'activité",
      showHidden = "Masquées"
    ),
    about = About(
      open = "À propos",
      title = "À propos de Tandu",
      body = "Tandu est un petit assistant pour choisir une activité amusante avec les enfants. Appuyez sur « Proposer une activité » pour une idée au hasard, ou parcourez la liste. Certains jeux se jouent dans l'application, d'autres sont des idées à faire hors-écran — parfaits pour la voiture, le canapé ou un après-midi pluvieux.",
      privacy = "Politique de confidentialité"
    ),
    installHelp = InstallHelp(
      title = "Ajoutez Tandu à l'écran d'accueil",
      body = "Sur iPhone ou iPad, ouvrez cette page dans Safari (les autres navigateurs ne peuvent pas l'installer), appuyez sur le bouton Partager en bas, puis choisissez « Sur l'écran d'accueil ». Tandu s'ouvrira comme une vraie application, en plein écran et utilisable hors ligne."
    ),
    menu = Menu(
      open = "Menu",
      feedback = "Envoyer un avis",
      language = "Langue",
      readAloud = "Lecture à voix haute"
    ),
    mode = Mode(
      choose = "Comment voulez-vous jouer ?",
      inApp = "Jouer dans l'app",
      offline = "Jouer hors ligne",
      lichess = "Jouer en ligne",
      external = "Ouvrir en ligne",
      p2p = "Jouer à deux appareils",
      experimentalBadge = "Expérimental",
      experimentalWarning = "Ce mode est expérimental et peut ne pas se connecter de façon fiable."
    ),
    printable = Printable(
      print = "Imprimer",
      blackAndWhite = "Noir et blanc",
      blackAndWhiteHint = "Aussi pour toutes les autres impressions",
      level = "Niveau",
      changeSettings = "Modifier les réglages",
      ownSettings = "Vos propres réglages",
      pages = "Pages",
      custom = "Personnalisé",
      answers = "Solutions",
      enlarge = "Agrandir l’aperçu",
      code = "Code",
      codeEdit = "Tapez le code d’une page imprimée pour imprimer les mêmes pages",
      codeInvalid = "Un code a 4 lettres ou chiffres, par exemple 7K2Q.",
      pageOf = (i, n) => s"Page $i sur $n",
      howToPlay = "Comment jouer",
      newPages = "Nouvelles pages",
      bookCode = "Code du livre",
      bookCodeHint = "« Nouvelles pages » donne au livre entier de nouvelles pages et un code, sur la couverture. Pour imprimer les mêmes pages encore une fois, tapez ce code ici."
    ),
    timer = Timer(
      name = "Minuteur",
      description = "Choisis une durée et lance le compte à rebours, bip à la fin",
      start = "Démarrer",
      pause = "Pause",
      restart = "Redémarrer"
    ),
    paint = Paint(
      name = "Peinture",
      description = "Dessine avec ton doigt : choisis une couleur et c'est parti",
      clear = "Effacer"
    ),
    offline = Offline(
      materials = Materials(
        paperPen = "papier + stylo",
        printer = "imprimante",
        scissors = "ciseaux",
        laminatorOptional = "plastifieuse (optionnel, pour réutiliser)",
        deck52 = "jeu de 52 cartes",
        chessBoard = "échiquier + pièces",
        checkersBoard = "damier + pions",
        board = "une surface plane",
        none = "rien — juste de l'imagination"
      ),
      battleships = BattleshipsOff(
        printTitle = "Bataille navale — plateaux pour deux",
        ownLabel = "Ma flotte",
        enemyLabel = "Eaux ennemies",
        rules = Rules("Comment jouer", List(
          "Dessinez votre flotte en secret sur « Ma flotte » (sautez cette étape si les navires sont déjà placés). Les navires sont à l'horizontale ou à la verticale ; ils ne doivent pas se toucher, même en diagonale.",
          "À tour de rôle, annoncez des coordonnées (lettre + chiffre). Notez les touches × et les manqués · sur « Eaux ennemies ».",
          "Sur une touche, dites « touché » ; quand le bateau entier tombe, dites « coulé ».",
          "Le premier qui coule toute la flotte adverse gagne."
        )),
        modeAsk = "Comment voulez-vous jouer à la bataille navale ?",
        sheetRule = "Les navires sont à l’horizontale ou à la verticale et ne se touchent pas, même par les coins. À tour de rôle, annoncez une case, par exemple B3.",
        form = BattleshipsForm("Grille", "Navires", "Navires déjà placés", "placés", "Nouveau placement", "Facile", "Moyen", "Difficile")
      ),
      memory = MemoryOff(
        printTitle = "Memory — découpez les cartes",
        cutHint = "Imprimez la feuille, découpez le long des lignes, mélangez face cachée et jouez.",
        rules = Rules("Comment jouer", List(
          "Mélangez les cartes et étalez-les face cachée en grille.",
          "Chacun son tour. Retournez deux cartes : si elles sont identiques, gardez-les et rejouez ; sinon, retournez-les.",
          "Celui qui a le plus de paires quand la table est vide gagne."
        )),
        form = MemoryForm("Paires", "Dos des cartes", "Nouvelles cartes", "Memory — dos des cartes", "Imprimez en recto verso, retournement sur le bord long.")
      ),
      hangman = HangmanOff(
        keeperTitle = "Mot pour celui qui tient le téléphone",
        keeperHint = "Tu tiens le téléphone, tu regardes le mot puis tu le caches. Les autres devinent des lettres et vous dessinez le pendu sur papier.",
        reveal = "Voir le mot",
        hide = "Cacher le mot",
        tap = "Touche pour voir",
        categorySetting = "Catégorie",
        categoryAny = "N'importe quel mot",
        categoryAnimals = "Animaux",
        categoryFoods = "Aliments",
        categoryCountries = "Pays",
        drawHint = "À chaque lettre fausse, dessine une partie du pendu.",
        rules = Rules("Comment jouer", List(
          "Quelqu'un choisit un mot (ou le téléphone) et trace des tirets sur papier — un par lettre.",
          "Les autres proposent des lettres une par une. Les bonnes vont sur les tirets ; les mauvaises sont notées à côté.",
          "Chaque mauvaise lettre ajoute une partie au dessin.",
          "Vous gagnez si vous complétez le mot avant la fin du dessin ; sinon vous perdez."
        )),
        gallowsTitle = "Comment dessiner la potence"
      ),
      chess = ChessOff(
        rules = Rules("Comment jouer", List(
          "Deux joueurs. Les blancs commencent ; un coup chacun à tour de rôle.",
          "Vous gagnez en faisant échec et mat au roi adverse.",
          "Un roi attaqué est « en échec » — le coup suivant doit le sortir de l'échec.",
          "Pas de coup légal et pas d'échec : partie nulle (pat)."
        )),
        pieces = Rules("Comment les pièces se déplacent", List(
          "Pion : une case en avant ; deux depuis sa case de départ. Prend en diagonale une case.",
          "Cavalier : en L — deux puis une, saute par-dessus.",
          "Fou : n'importe quel nombre de cases en diagonale.",
          "Tour : n'importe quel nombre de cases en ligne droite.",
          "Dame : n'importe quel nombre de cases dans toute direction.",
          "Roi : une case dans toute direction."
        )),
        specials = Rules("Coups spéciaux", List(
          "Roque : le roi avance de deux cases vers une tour ; la tour saute de l'autre côté. Possible si aucun n'a bougé, aucune pièce entre eux et le roi ne traverse pas l'échec.",
          "Prise en passant : un pion qui vient d'avancer de deux cases peut être pris par un pion adverse contigu — uniquement au coup suivant.",
          "Promotion : un pion qui atteint la dernière rangée devient dame (ou tour/fou/cavalier)."
        )),
        printTitle = "Échecs — comment les pièces se déplacent",
        lichessLabel = "Ouvrir Lichess"
      ),
      ticTacToe = TicTacToeOff(
        rules = Rules("Comment jouer", List(
          "Dessinez une grille 3×3 sur papier.",
          "À tour de rôle, marquez X ou O sur une case vide.",
          "Le premier à aligner trois symboles — ligne, colonne ou diagonale — gagne."
        )),
        gomokuTipTitle = "Vous maîtrisez ?",
        gomokuTip = "Essayez gomoku : grille plus grande, cinq en ligne. Même idée, beaucoup plus intéressant."
      ),
      fourInARow = FourInARowOff(
        rules = Rules("Comment jouer", List(
          "Utilisez un plateau imprimé, ou dessinez une grille de 7 cases de large et 6 de haut.",
          "À tour de rôle, choisissez une colonne. Votre symbole (X ou O) va dans la case libre la plus basse de cette colonne, comme s'il tombait.",
          "Le premier à aligner quatre symboles — ligne, colonne ou diagonale — gagne.",
          "Si la grille est pleine sans alignement de quatre, c'est un match nul."
        ))
      ),
      solitaire = SolitaireOff(
        rules = Rules("Klondike — comment jouer", List(
          "Distribuez sept colonnes : 1, 2, 3, 4, 5, 6, 7 cartes. La carte du haut face visible.",
          "Le reste forme la pioche ; retournez une (ou trois) carte vers la défausse.",
          "Construisez sur le tableau en descendant et en couleurs alternées. Déplacez les suites en bloc. Une colonne vide accepte un roi.",
          "Construisez les fondations par couleur, de l'as au roi. Vous gagnez quand les quatre sont complètes."
        )),
        setupExample = "Disposition initiale"
      ),
      categories = CategoriesOff(
        printTitle = "Feuille de Petit Bac",
        categoriesLabel = "Catégorie",
        scoresLabel = "Score",
        totalLabel = "Total",
        curatedNote = "Une lettre par colonne. Remplissez un mot par catégorie qui commence par cette lettre.",
        rules = Rules("Comment jouer", List(
          "À chaque manche, appuyez sur Nouvelle manche ci-dessous pour tirer une lettre. Chacun l'écrit en haut de la colonne vide suivante.",
          "Lancez un minuteur (environ 3 minutes). Chacun essaie d'écrire un mot par catégorie qui commence par cette lettre.",
          "À la fin, comparez : un point par réponse unique ; si deux joueurs ont le même mot, personne ne marque.",
          "Jouez toutes les colonnes. Additionnez les points dans la ligne Total ; le plus grand total gagne."
        )),
        form = CategoriesForm("Catégories", "De base", "Variées", "Manches", "Autres catégories")
      ),
      checkers = CheckersOff(
        rules = Rules("Comment jouer", List(
          "Chaque joueur a 12 pions sur les cases sombres des trois rangées du fond.",
          "Avancez en diagonale vers une case sombre vide. Capturez en sautant un pion adverse adjacent vers la case vide derrière.",
          "Si une prise est possible, elle est obligatoire ; les prises multiples continuent dans le même tour.",
          "Au dernier rang, le pion est couronné — la dame se déplace et capture dans les deux sens.",
          "Vous gagnez en capturant tous les pions adverses ou en les bloquant."
        )),
        lichessLabel = "Ouvrir lidraughts"
      ),
      sudoku = SudokuOff(
        printTitle = "Sudoku",
        sheetHint = "Imprimez la feuille, prenez un stylo et résolvez. Activez Solutions pour les ajouter à la fin.",
        form = SudokuForm(
          size = "Taille",
          symbols = "Symboles",
          symbolsShapes = "Formes",
          symbolsDigits = "Chiffres",
          level = "Difficulté",
          perPage = "Grilles par page"
        ),
        rules = Rules("Comment jouer", List(
          "Remplissez la grille pour que chaque ligne, chaque colonne et chaque carré 3×3 contienne chaque chiffre de 1 à 9 exactement une fois.",
          "Les chiffres donnés ne changent pas. Notez les candidats en petit quand vous hésitez.",
          "Procédez par élimination : si une case n'accepte qu'un seul chiffre, c'est la réponse."
        ))
      ),
      maze = MazeOff(
        printTitle = "Labyrinthes — aide la souris à trouver le fromage",
        sheetHint = "Imprimez la feuille et tracez au crayon un chemin de la souris au fromage. Un seul passage par labyrinthe.",
        form = MazeForm(
          size = "Taille",
          loops = "Boucles",
          loopsOff = "Aucune",
          loopsFew = "Quelques-unes",
          loopsMany = "Beaucoup",
          perPage = "Labyrinthes par page",
          style = "Style",
          styleWinding = "Sinueux",
          styleBalanced = "Équilibré",
          styleBranchy = "Ramifié",
          shapes = "Formes",
          shapeAll = "Toutes",
          shapeSquare = "Carré",
          shapeCircle = "Cercle",
          shapeHex = "Hexagone"
        ),
        rules = Rules("Comment jouer", List(
          "Pars de la souris 🐭 et trouve le chemin jusqu'au fromage 🧀.",
          "On ne traverse pas les murs — suis seulement les couloirs ouverts.",
          "Cul-de-sac ? Reviens en arrière et essaie un autre tournant."
        ))
      ),
      dotToDot = DotToDotOff(
        printTitle = "Points à relier — du 1 jusqu'au bout",
        sheetHint = "Imprimez la feuille et reliez les points au crayon, en partant du 1. À la fin, reliez le dernier point au 1 pour terminer le dessin.",
        rules = Rules("Comment jouer", List(
          "Trouve le point numéro 1 et trace une ligne jusqu'au 2, puis au 3, et ainsi de suite.",
          "Arrivé au dernier point, relie-le au point 1.",
          "Un dessin apparaît — colorie-le si tu veux !"
        ))
      ),
      wordSearch = WordSearchOff(
        printTitle = "Mots mêlés — trouve les mots cachés",
        sheetHint = "Imprimez la feuille et entourez chaque mot trouvé. La liste est sous la grille.",
        wordsLabel = "Trouve ces mots",
        form = WordSearchForm(
          perPage = "Grilles par page",
          size = "Taille",
          words = "Mots",
          directions = "Directions",
          diagonal = "Diagonale",
          backwards = "À l’envers"
        ),
        rules = Rules("Comment jouer", List(
          "Chaque mot de la liste est caché dans la grille de lettres.",
          "Les mots vont en ligne droite — à l'horizontale, à la verticale ou en diagonale, parfois à l'envers.",
          "Entoure chaque mot trouvé et raye-le de la liste."
        ))
      ),
      guideRobot = GuideRobotOff(
        printTitle = "Guide le robot",
        sheetHint = "Imprimez la feuille. Écrivez les commandes qui mènent le robot à l’arrivée, ou suivez un programme et marquez où le robot s’arrête.",
        writeLabel = "Écris le programme",
        form = GuideRobotForm(
          tasks = "Tâches",
          taskWrite = "Écris le programme",
          taskStop = "Où s’arrête-t-il ?",
          perPage = "Plateaux par page",
          size = "Taille",
          commands = "Commandes",
          arrows = "Flèches",
          turns = "Virages",
          walls = "Murs",
          star = "Ramasse d’abord une ⭐",
          length = "Longueur du programme",
          keyForward = "avancer",
          keyLeft = "tourner à gauche",
          keyRight = "tourner à droite",
          stopLabel = "Marque où le robot s’arrête"
        ),
        rules = Rules("Comment jouer", List(
          "Le robot 🤖 démarre sur la grille. Chaque plateau montre quelles commandes utiliser.",
          "Flèches (↑ ↓ ← →) : une case par flèche.",
          "Virages : ↑ avancer, ↺ tourner à gauche, ↻ tourner à droite. La petite flèche montre où regarde le robot.",
          "Écris le programme : mène le robot à l’arrivée 🏁, en passant d’abord par l’étoile ⭐ s’il y en a une. Les murs 🧱 bloquent le passage.",
          "Où s’arrête-t-il ? Suis le programme imprimé et marque la case où le robot s’arrête."
        ))
      ),
      seekAndFind = SeekAndFindOff(
        printTitle = "Cherche et trouve — trouve et entoure",
        countPrintTitle = "Cherche et trouve — compte et entoure",
        sheetHint = "Imprimez la feuille et entourez toutes les images de la liste — ou comptez-les et entourez les bons nombres.",
        findLabel = "Cherche et entoure :",
        countLabel = "Compte chaque image et entoure le bon nombre :",
        countSheetName = "Comptage",
        form = SeekAndFindForm(
          task = "Tâche",
          taskFind = "Cherche et entoure",
          taskCount = "Compte",
          theme = "Thème",
          themeAll = "Tous",
          kinds = "Sortes d'images",
          perKind = "Combien de chaque sorte",
          extras = "Autres images",
          layout = "Disposition",
          tidy = "Rangée",
          mixed = "Mixte",
          wild = "Folle",
          lookAlikes = "Images qui se ressemblent",
          showCounts = "Afficher combien il faut en trouver",
          answer = "Réponse",
          answerCircle = "Entoure un nombre",
          answerWrite = "Écris le nombre",
          countWriteTitle = "Cherche et trouve — compte et écris",
          countWriteLabel = "Compte chaque image et écris le nombre dans sa case :"
        ),
        rules = Rules("Comment jouer", List(
          "Regarde la liste en haut de la feuille.",
          "Trouve chaque image de la liste dans la scène et entoure-la.",
          "Sur la feuille de comptage, compte chaque sorte d'image et entoure le bon nombre à côté."
        ))
      )
    ),
    ticTacToe = TicTacToe(
      name = "Morpion",
      description = "Le classique 3 en ligne ou Gomoku 5 en ligne.",
      turn = "Tour",
      wins = "gagne !",
      chooseVariant = "Choisir le jeu",
      changeVariant = "Changer de jeu",
      classic = TttVariant("Classique", "Plateau 3×3, 3 en ligne. Rapide et simple."),
      gomoku = TttVariant("Gomoku", "Plateau 10×10, 5 en ligne. Stratégie plus difficile."),
      form = TttForm("Jeu", "Morpion (3×3)", "Gomoku (cinq en ligne)", "Grilles par page", "Grille", countedFr("grille", "grilles"))
    ),
    rollAndDraw = RollAndDraw(
      name = "Lance et dessine",
      theme = "Thème",
      roll = "Lancer",
      note = "Lance le dé une fois pour chaque ligne et dessine la partie qui a le même nombre. Puis relance pour la ligne suivante !",
      newChart = "Nouveaux tableaux",
      rows = RollRows("Corps", "Yeux", "Bouche", "Bras", "Jambes", "Sur la tête"),
      monster = RollTheme("Monstre", "Lance un monstre", "Dessine ton monstre ici", "Mon monstre s'appelle"),
      robot = RollTheme("Robot", "Lance un robot", "Dessine ton robot ici", "Mon robot s'appelle"),
      alien = RollTheme("Extraterrestre", "Lance un extraterrestre", "Dessine ton extraterrestre ici", "Mon extraterrestre s'appelle"),
      rules = Rules("Comment jouer", List(
        "Il faut un dé, un crayon et des crayons de couleur. Chaque enfant a sa feuille.",
        "Lance le dé pour la première ligne, le corps. Trouve la colonne avec le même nombre de points et dessine ce corps dans le grand cadre.",
        "Relance pour chaque ligne suivante et ajoute cette partie à ton dessin.",
        "Les formes grises en pointillé montrent seulement où une partie rejoint le corps. Ne les dessine pas.",
        "À la fin, colorie ta créature et donne-lui un nom."
      ))
    ),
    dotsAndBoxes = DotsAndBoxes(
      name = "Petits carrés",
      note = "Chacun son tour, reliez deux points voisins. Qui ferme un carré écrit son initiale dedans et rejoue. Le plus de carrés gagne.",
      rules = Rules("Comment jouer", List(
        "Chaque joueur a un stylo (de couleurs différentes, c'est mieux). 2 joueurs.",
        "Chacun son tour, tracez un trait entre deux points voisins, à l'horizontale ou à la verticale (pas en biais).",
        "Si ton trait ferme le quatrième côté d'un carré, écris ton initiale dedans et trace un autre trait.",
        "Quand tous les carrés sont fermés, comptez-les. Celui qui en a le plus gagne."
      ))
    ),
    paperSoccer = PaperSoccer(
      name = "Football sur papier",
      field = "Terrain",
      note = "Trace un trait vers un point voisin (en biais aussi). Jamais sur un trait ni le long du bord. Ballon sur un point déjà utilisé ou au bord : rejoue. Marque dans l'autre but. Bloqué : tu perds.",
      rules = Rules("Comment jouer", List(
        "Le ballon part du gros point. Avance-le d'un point dans l'une des 8 directions.",
        "Ne trace jamais sur un trait déjà là, ni le long du bord.",
        "Si le ballon s'arrête sur un point qui a déjà un trait, ou au bord, rejoue.",
        "Marque dans le but de l'autre joueur. Si tu ne peux plus bouger, tu perds."
      ))
    ),
    fourInARow = FourInARow(
      name = "Quatre en ligne",
      description = "Lâche tes jetons et aligne-en quatre avant ton adversaire.",
      turn = "Tour",
      wins = "gagne !",
      chooseOpponent = "Contre qui joues-tu ?",
      changeOpponent = "Changer d'adversaire",
      friend = TttVariant("Deux joueurs", "Jouez chacun votre tour sur le même appareil."),
      computer = TttVariant("Contre l'ordinateur", "Joue seul contre l'ordinateur."),
      you = "Toi",
      thinking = "L'ordinateur réfléchit…",
      computerWins = "L'ordinateur gagne !"
    ),
    battleships = Battleships(
      name = "Bataille navale",
      description = "Coulez la flotte de l'adversaire sur une grille 10×10.",
      yourTurn = "Votre tour",
      fireAt = "Touchez une case du plateau adverse pour tirer.",
      hit = "Touché !",
      miss = "Manqué.",
      sunk = "Bateau coulé !",
      allSunk = "Flotte détruite !",
      showMyBoard = "Afficher mon plateau",
      hideMyBoard = "Cacher mon plateau",
      enemyBoard = "Eaux ennemies",
      endTurn = "Fin du tour",
      p2p = BattleshipsP2P(
        title = "Jouer à deux appareils",
        intro = "Connectez deux téléphones pour jouer avec des plateaux cachés. Un appareil crée la partie, l'autre rejoint avec le même code.",
        create = "Créer une partie",
        join = "Rejoindre",
        connect = "Connecter",
        shareCode = "Partagez ce code avec l'autre appareil",
        enterCode = "Saisissez le code de l'autre appareil",
        waiting = "En attente de l'autre appareil…",
        yourTurn = "Votre tour",
        opponentTurn = "Tour de l'adversaire",
        waitingShot = "En attente de son tir…",
        waitingResolve = "En attente du résultat…",
        youWin = "Vous gagnez !",
        youLose = "Vous perdez."
      )
    ),
    wordAssociation = WordAssociation(
      name = "Association de mots",
      description = "Dites le premier mot qui vous vient à l'esprit.",
      hint = "Chacun son tour. Chaque joueur dit le premier mot que lui inspire le précédent.",
      nextWord = "Nouveau mot"
    ),
    categoriesGame = Categories(
      name = "Catégories",
      description = "Nommez des choses d'une catégorie, toutes commençant par une lettre donnée.",
      hint = "Chacun son tour. Celui qui hésite ou répète perd la manche.",
      next = "Nouvelle manche",
      startingWith = "commençant par la lettre"
    ),
    solitaire = Solitaire(
      name = "Solitaire",
      description = "Le jeu de cartes classique en solo.",
      undo = "Annuler",
      newGame = "Nouvelle partie"
    ),
    memory = Memory(
      name = "Memory",
      description = "Trouvez les paires identiques. Chacun son tour.",
      turn = "Tour",
      wins = "gagne !",
      chooseVariant = "Choisir la taille",
      changeVariant = "Changer la taille",
      easy = MemoryVariant("Facile", "6 paires — petit échauffement."),
      medium = MemoryVariant("Moyen", "8 paires — vraie partie."),
      hard = MemoryVariant("Difficile", "12 paires — pour les yeux vifs.")
    ),
    hangman = Hangman(
      name = "Le pendu",
      description = "Devinez le mot, lettre par lettre.",
      livesLeft = "Vies :",
      newWord = "Nouveau mot",
      youWon = "Trouvé !",
      youLost = "Plus d'essais."
    ),
    checkers = Checkers(
      name = "Dames",
      description = "Capturez toutes les pièces de l'adversaire ou bloquez-le.",
      turn = "Tour"
    ),
    chess = Chess(
      name = "Échecs",
      description = "Le classique jeu de stratégie.",
      turn = "Tour",
      check = "Échec !"
    ),
    twentyQuestions = TwentyQuestions(
      name = "20 questions",
      description = "Quelqu'un pense à une chose. Les autres ont 20 questions oui/non pour deviner.",
      hint = "Le maître du mot : touche « Révéler » pour jeter un œil, puis cache. Touche « Posée ! » à chaque question.",
      hidden = "🤫 caché",
      reveal = "Révéler",
      hide = "Cacher",
      questionsLeft = "Questions restantes :",
      askedOne = "Posée !",
      undo = "−1",
      outOfQuestions = "Plus de questions ! À vous de deviner.",
      newWord = "Nouveau mot"
    ),
    storyBuilding = StoryBuilding(
      name = "Histoire à plusieurs",
      description = "Inventez une histoire ensemble, morceau par morceau.",
      hint = "Pas d'aide de l'app — juste les règles. Chacun son tour, voyez où l'histoire vous emmène.",
      howTitle = "Comment jouer",
      step1 = "Quelqu'un commence par un morceau — un mot ou une phrase.",
      step2 = "Chacun son tour ajoute un morceau qui continue l'histoire.",
      step3 = "Essayez que ça ait du sens. Riez quand ça en a plus.",
      variantsTitle = "Choisissez l'unité",
      variantWord = "Un mot chacun — rapide, chaotique, parfait pour les courtes parties.",
      variantSentence = "Une phrase chacun — plus lent, mais ça donne une vraie histoire."
    ),
    lastLetter = LastLetter(
      name = "Dernière lettre",
      description = "Chaque mot commence par la dernière lettre du précédent.",
      hint = "Chacun son tour. Dites un mot qui commence par la dernière lettre du mot précédent. Sans répétition.",
      newLetter = "Nouvelle lettre"
    ),
    wouldYouRather = WouldYouRather(
      name = "Ceci ou cela ?",
      description = "Choisis entre deux options farfelues — et dis pourquoi.",
      hint = "Lisez les deux. Chacun en choisit une et dit pourquoi. Pas de mauvaise réponse.",
      prefix = "Tu préfères ?",
      or = "ou",
      next = "Nouveau dilemme"
    ),
    dice = Dice(
      name = "Dés virtuels",
      description = "Lancez des dés quand vous avez perdu les vrais",
      roll = "Lancer",
      dice = "Dés",
      sides = "Faces",
      lastRolls = "Derniers lancers",
      total = "Total"
    ),
    sudoku = Sudoku(
      name = "Sudoku",
      description = "Remplissez la grille 9×9 avec 1–9 sur chaque ligne, colonne et carré.",
      chooseVariant = "Choisir la difficulté",
      changeVariant = "Changer la difficulté",
      newGame = "Nouvelle partie",
      undo = "Annuler",
      pencil = "Crayon",
      assist = "Aide",
      emoji4 = SudokuVariant("Images 4×4", "Quatre images — parfait pour les petits."),
      emoji6 = SudokuVariant("Images 6×6", "Six images — un cran au-dessus."),
      easy = SudokuVariant("Facile", "Plus d'indices — un démarrage doux."),
      medium = SudokuVariant("Moyen", "Moins d'indices — un vrai défi."),
      hard = SudokuVariant("Difficile", "Peu d'indices — pour les experts.")
    ),
    minesweeper = Minesweeper(
      name = "Démineur",
      description = "Découvrez le plateau sans toucher de mine.",
      chooseVariant = "Choisir la taille",
      changeVariant = "Changer la taille",
      newGame = "Nouvelle partie",
      playing = "Attention aux mines…",
      youWon = "Déminé !",
      youLost = "Boum !",
      revealMode = "Révéler",
      flagMode = "Drapeau",
      easy = MinesweeperVariant("Facile", "9×9 avec 10 mines."),
      medium = MinesweeperVariant("Moyen", "12×12 avec 25 mines."),
      hard = MinesweeperVariant("Difficile", "16×12 avec 40 mines.")
    ),
    dotToDot = DotToDot(
      name = "Points à relier",
      description = "Relie les points numérotés pour découvrir un dessin.",
      instruction = "Touche les points dans l'ordre, en commençant par le 1 — le dessin va apparaître.",
      won = "Tu as découvert le dessin ! ✨",
      newGame = "Nouveau dessin",
      form = DotForm(
        dots = "Points",
        upTo15 = "Jusqu'à 15",
        upTo30 = "Jusqu'à 30",
        upTo45 = "Jusqu'à 45",
        scene = "Scène",
        themes = DotThemes(
          sea = "Sous la mer",
          farm = "À la ferme",
          forest = "Dans la forêt",
          jungle = "Dans la jungle",
          space = "Dans l'espace",
          garden = "Au jardin",
          town = "En ville",
          sky = "Dans le ciel",
          winter = "L'hiver",
          dinosaurs = "Dinosaures"
        ),
        perPage = "Dessins par page",
        presetEasy = "Facile",
        presetMedium = "Moyen",
        presetHard = "Difficile",
        newSheet = "Nouvelle fiche"
      )
    ),
    letterTracing = LetterTracing(
      name = "Écriture",
      description = "Repasse les lettres et les chiffres.",
      instruction = "Repasse la forme grise avec ton doigt.",
      previous = "Précédent",
      next = "Suivant",
      upper = "Majuscules",
      lower = "Minuscules",
      numbers = "Chiffres",
      random = "Au hasard",
      printTitle = "Écriture — fiche",
      form = TraceForm(
        what = "Quoi écrire",
        ownText = "Texte libre",
        text = "Texte",
        placeholder = "ex. A-, m-p, Ola",
        pairs = "Paires (Aa)",
        pictureWords = "Mots illustrés",
        guide = "Modèle",
        trace = "Repasser",
        fade = "De moins en moins",
        write = "Écrire",
        size = "Taille",
        big = "Grande",
        medium = "Moyenne",
        small = "Petite",
        cols2 = "2 colonnes",
        random = "Ordre aléatoire",
        presetEasy = "Facile",
        presetMedium = "Moyen",
        presetHard = "Difficile",
        newSheet = "Nouvelle fiche"
      )
    ),
    seekAndFind = SeekAndFind(
      name = "Cherche et trouve",
      description = "Repère les images cachées dans une scène bien remplie.",
      seekMode = "Trouve-les toutes",
      seekModeDesc = "Touche chaque image de la liste.",
      countMode = "Combien y en a-t-il ?",
      countModeDesc = "Compte les images et choisis le nombre.",
      instruction = "Cherche et touche toutes les images de la liste ci-dessus.",
      countInstruction = "Compte bien, puis touche le bon nombre.",
      howMany = "Combien de {} ?",
      won = "Tu les as toutes trouvées ! 👀",
      countWon = "C'est exact ! 🎉",
      newGame = "Nouvelle scène",
      easy = "Facile",
      medium = "Moyen",
      hard = "Difficile"
    ),
    maze = Maze(
      name = "Labyrinthe",
      description = "Aide la souris à trouver le fromage.",
      instruction = "Balaie ou glisse pour mener la souris au fromage — les flèches marchent aussi.",
      won = "Tu as trouvé le fromage ! 🧀",
      clearPath = "Effacer le chemin",
      newGame = "Nouveau labyrinthe",
      easy = MazeVariant("Facile", "10×10 avec des boucles douces."),
      medium = MazeVariant("Moyen", "16×16, un seul passage."),
      hard = MazeVariant("Difficile", "24×24, un vrai labyrinthe.")
    ),
    wordSearch = WordSearch(
      name = "Mots mêlés",
      description = "Trouve les mots cachés dans la grille.",
      instruction = "Glisse sur les lettres pour tracer un mot — à l'horizontale, à la verticale ou en diagonale.",
      foundLabel = "Trouvés",
      won = "Tu les as tous trouvés ! 🔍",
      newGame = "Nouvelle grille",
      easy = WordSearchVariant("Facile", "8×8, 6 mots, horizontal et vertical."),
      medium = WordSearchVariant("Moyen", "11×11, 8 mots, avec diagonales."),
      hard = WordSearchVariant("Difficile", "13×13, 10 mots, dans tous les sens.")
    ),
    guideRobot = GuideRobot(
      name = "Guide le robot",
      description = "Programme les flèches pour conduire le robot à l'arrivée.",
      instruction = "Touche les flèches pour tracer un chemin, puis appuie sur Go pour lancer le robot.",
      instructionTurns = "Touche avancer et les boutons de rotation pour diriger le robot, puis appuie sur Go.",
      programLabel = "Ton programme",
      emptyProgram = "Touche les flèches ci-dessous pour ajouter des pas.",
      run = "Go ▶",
      undo = "Annuler",
      clear = "Effacer",
      starHint = "Passe sur l'étoile ⭐ avant d'atteindre l'arrivée 🏁.",
      won = "Le robot est arrivé ! 🤖",
      crashed = "Boum ! Le robot a heurté un mur. Réessaie.",
      missed = "Le robot n'a pas atteint l'arrivée. Réessaie.",
      missedStar = "Attrape d'abord l'étoile ⭐ ! Réessaie.",
      tryAgain = "Réessayer",
      newGame = "Nouveau défi",
      easy = GuideRobotVariant("Facile", "5×5, chemin libre vers l'arrivée."),
      medium = GuideRobotVariant("Moyen", "6×6 avec des murs à contourner."),
      hard = GuideRobotVariant("Difficile", "6×6 — attrape l'étoile, puis l'arrivée.")
    ),
    wordBuilder = WordBuilder(
      name = "Lis et écris",
      description = "Forme des mots et choisis l'image qui correspond.",
      easy = WordBuilderLevel("Facile", "Mots courts, pas de lettres en plus."),
      medium = WordBuilderLevel("Moyen", "Mots plus longs, quelques lettres en plus."),
      hard = WordBuilderLevel("Difficile", "Mots longs avec lettres en plus."),
      correct = "Bravo !",
      nextWord = "Mot suivant",
      skip = "Passer",
      printTitle = "Lis et écris — fiche",
      form = WordForm(
        types = "Types de page",
        words = "Mots",
        short = "Courts",
        medium = "Moyens",
        long = "Longs",
        caps = "Majuscules",
        mix = "Mélanger les types sur une page",
        newSheet = "Nouveaux mots",
        spell = WordPageText("Écris le mot", "Avec les lettres, écris le mot de l'image."),
        missing = WordPageText("Lettres manquantes", "Écris les lettres qui manquent. Les lettres utiles sont sous chaque mot."),
        read = WordPageText("Lis et entoure", "Lis le mot. Entoure son image."),
        matchUp = WordPageText("Relie", "Relie chaque mot à son image."),
        secret = WordPageText("Mot secret", "Écris la première lettre de chaque image. Dessine le mot trouvé."),
        cross = WordPageText("Mots croisés en images", "Écris le nom de chaque image dans la grille. → horizontal, ↓ vertical."),
        draw = "dessine-le"
      )
    ),
    mathPractice = MathPractice(
      name = "Maths",
      description = "Compter, comparer, additionner et soustraire.",
      easy   = MathPracticeLevel("Facile",    "Compter et comparer avec des images, jusqu'à 10."),
      medium = MathPracticeLevel("Moyen",     "Additions et soustractions jusqu'à 10."),
      hard   = MathPracticeLevel("Difficile", "Jusqu'à 20 avec nombre manquant."),
      howMany = "Combien ?",
      pickGroup = "Choisis le bon groupe",
      correct = "Bravo !",
      nextProblem = "Suivant",
      skip = "Passer",
      printTitle = "Maths — fiche",
      printHint = "Choisis les types de page et les nombres, puis imprime.",
      plus = "plus",
      minus = "moins",
      equals = "égale",
      whatNumber = "quel nombre",
      compare = "est plus grand ou plus petit que",
      form = MathForm(
        types = "Types de page",
        numbers = "Nombres jusqu'à",
        crossing = "Passage de la dizaine",
        pictures = "Images",
        upTo = "Jusqu'à",
        start = "DÉPART",
        newSheet = "Nouveaux exercices",
        practice = MathPageText("Exercices", "Écris les résultats."),
        word = MathPageText("Mot secret", "Calcule chaque opération. Trouve le résultat dans la clé et écris sa lettre dans la case."),
        pyramids = MathPageText("Pyramides de nombres", "Chaque brique est la somme des deux briques en dessous. Complète les briques vides."),
        path = MathPageText("Labyrinthe à calculs", "Trace un trait du DÉPART au drapeau. Tu ne peux passer une porte que si son calcul donne le nombre du cercle."),
        pathPictures = "Trace un trait du DÉPART au drapeau. Tu ne peux passer une porte que si elle a autant d'objets que le nombre du cercle.",
        practicePictures = "Compte et écris les réponses. Pour un moins, barre d'abord autant d'objets.",
        scales = MathPageText("Balances", "Les deux côtés pèsent pareil. Écris le poids qui manque.")
      )
    ),
    clock = Clock(
      name = "Horloge",
      description = "Apprends à lire l'heure.",
      matchName = "Lis l'horloge",
      matchDesc = "Associe l'analogique et le numérique, au quart d'heure.",
      todName = "Moment de la journée",
      todDesc = "Nomme le moment de la journée d'après l'heure.",
      formatLabel = "Horloge",
      format12 = "12 heures",
      format24 = "24 heures",
      whatTime = "Quelle heure est-il ?",
      pickClock = "Choisis la bonne horloge",
      partOfDay = "Quel moment de la journée ?",
      morning = "Matin",
      afternoon = "Après-midi",
      evening = "Soir",
      night = "Nuit",
      correct = "Bravo !",
      next = "Suivant",
      skip = "Passer"
    ),
    reading = Reading(
      name = "L'heure de la lecture",
      description = "Lisez un classique ensemble.",
      hint = "Ci-dessous, quelques idées pour vous inspirer.",
      search = "Rechercher",
      freeEbook = "E-book",
      bandTots = "0–3 ans",
      bandPicture = "3–6 ans",
      bandChapter = "5–9 ans",
      bandOlder = "8+ ans"
    ),
    memoryChain = MemoryChain(
      name = "Le train de la mémoire",
      description = "Répète toute la liste, puis ajoute un élément.",
      hint = "Chacun son tour. Chaque joueur répète tout ce qui a été dit, dans l'ordre, puis ajoute une nouvelle chose. Casse la chaîne et tu es éliminé.",
      newTheme = "Nouveau thème"
    ),
    iSpy = ISpy(
      name = "Je vois, je vois",
      description = "Repère un objet autour de toi et donne un indice.",
      hint = "Un jeu d'observation — idéal avec des choses que vous voyez tous maintenant.",
      howTitle = "Comment jouer",
      step1 = "Un joueur choisit en secret une chose que tout le monde peut voir.",
      step2 = "Il donne un seul indice, comme « Je vois quelque chose de rouge ».",
      step3 = "Les autres devinent à voix haute. Le premier qui trouve choisit ensuite.",
      tipsTitle = "Idées d'indices",
      tip1 = "Par couleur, forme, taille ou matière.",
      tip2 = "Ou par première lettre : « …quelque chose qui commence par B »."
    ),
    workbook = Workbook(
      name = "Cahier d'activités",
      bannerTitle = "Imprimer un cahier d'activités",
      bannerSubtitle = "Un cahier tout neuf à chaque fois : choisissez, imprimez, jouez.",
      noBooksYet = "Pas encore de cahier. Créez-en un : un cahier tout neuf en quelques gestes.",
      createBook = "Créer un cahier",
      unnamedBook = "Sans titre",
      deleteBook = "Supprimer le cahier",
      deleteConfirmBody = "Supprimer « {} » ? Cette action est définitive.",
      replaceWithPreset = "Remplacer par un modèle",
      age45 = "4–5 ans",
      age67 = "6–7 ans",
      age8plus = "8 ans et +",
      travel = "Spécial voyage",
      mathBoost = "Coup de pouce en maths",
      emptyPreset = "Vide",
      coverPage = "Couverture",
      namePlaceholder = "Nom du cahier",
      emojiLabel = "Image du cahier",
      printBook = "Imprimer le cahier",
      printingBook = "Préparation…",
      addPages = "Ajouter des pages",
      empty = "Choisissez un modèle ou ajoutez des pages.",
      previewLabel = "Aperçu",
      fewer = "Moins",
      more = "Plus",
      paperName = "Feuille",
      paperBlank = "Vierge",
      paperLined = "Lignée",
      paperSquared = "Quadrillée",
      paperHandwriting = "Lignes d'écriture",
      paperKind = "Type",
      paperSize = "Taille",
      paperSmall = "Petite",
      paperMedium = "Moyenne",
      paperLarge = "Grande",
      paperDescription = "Feuilles vierges, lignées, quadrillées et à lignes d'écriture à imprimer.",
      reorder = "Réorganiser",
      share = "Partager",
      shareCopied = "Lien copié !",
      shareManual = "Copie automatique impossible — copiez ce lien :",
      saveFailed = "Échec de l'enregistrement — le stockage du navigateur est peut-être plein ou bloqué. Les modifications récentes risquent d'être perdues.",
      exportBooks = "Tout exporter",
      importBooks = "Importer",
      importFailed = "Ce fichier n'est pas un export de cahiers."
    ),
    catalog = Catalog(
      title = "Catalogue à imprimer",
      intro = "Tout ce que Tandu peut imprimer. Touchez une page pour l'ouvrir.",
      printTitle = "Qu'aimerais-tu imprimer ?",
      printCatalog = "Imprimer le catalogue",
      printCatalogText = "Toutes les pages d'exemple, 9 par feuille A4, chacune avec son numéro. Choisissez sur papier avec votre enfant, puis retrouvez le numéro ici.",
      open = "Ouvrir",
      addToWorkbook = "Ajouter au cahier",
      newBook = "Nouveau cahier",
      openBook = "Ouvrir le cahier",
      noBook = "Pas encore de cahier",
      chooseBook = "Choisir un cahier",
      changeBook = "Changer de cahier",
      addTo = "Ajouter à « {} »",
      addToNewBook = "Ajouter à un nouveau cahier",
      showBook = "Voir les fiches du cahier",
      inBook = "dans le cahier",
      remove = "Retirer",
      bookEmpty = "Ce cahier n'a pas encore de fiches. Ouvrez une page du catalogue et touchez « Ajouter au cahier ».",
      sheetCount = countedFr("fiche", "fiches"),
      pageCount = countedFr("page", "pages"),
      homeDesc = "Toutes les fiches à imprimer sur une page : laissez votre enfant choisir.",
      countCircle = "Compte et entoure",
      countWrite = "Compte et écris",
      numbers = "Nombres",
      filterAll = "Tout",
      worksheets = "Fiches",
      toPlay = "Pour jouer"
    )
  )

  val de: Strings = Strings(
    drawAndGuess = DrawAndGuess(
      name = "Montagsmaler",
      description = "Male das geheime Wort und lass die anderen raten.",
      handoff = "Gib das Gerät dem Künstler — nur er darf schauen!",
      showWord = "Mein Wort zeigen",
      yourWordIs = "Dein geheimes Wort:",
      secretHint = "Nicht sagen — malen!",
      startDrawing = "Los geht's",
      peek = "Spicken",
      guessed = "Erraten! 🎉",
      giveUp = "Wort zeigen",
      theWordWas = "Das Wort war:",
      nextRound = "Nächster Künstler"
    ),
    jigsaw = Jigsaw(
      name = "Puzzle",
      description = "Füge die Teile zum Bild zusammen.",
      instruction = "Zieh die Teile auf das Brett, um das Bild zu vervollständigen.",
      newPicture = "Neues Bild",
      shuffle = "Mischen",
      peek = "Spickeln",
      photo = "Dein Foto",
      won = "Geschafft! 🎉",
      easy = JigsawVariant("Leicht", "9 Teile — ein sanfter Start."),
      medium = JigsawVariant("Mittel", "16 Teile — ein echtes Puzzle."),
      hard = JigsawVariant("Schwer", "25 Teile — für Geduldige.")
    ),
    freezeDance = FreezeDance(
      name = "Stopptanz",
      description = "Tanz zur Musik — und friere ein, wenn sie stoppt!",
      instruction = "Drücke Start und tanze. Wenn die Musik stoppt, einfrieren! Wer sich zuletzt bewegt, setzt eine Runde aus.",
      start = "Musik starten ▶",
      stop = "Stopp",
      danceCue = "Tanzen! 🕺",
      freezeCue = "Einfrieren! 🧊",
      srcSynth = "Eingebaut",
      srcSongs = "Lieder",
      synthHint = "Jedes Mal eine neue, fröhliche Melodie — ohne Einrichtung, auch offline.",
      songsHint = "Tippe auf ein Lied, um es zu laden — oder füge unten dein eigenes hinzu.",
      pasteLabel = "Oder füge einen Link ein",
      linkPlaceholder = "YouTube- oder Audio-Link…",
      linkLoad = "Laden",
      linkInvalid = "Link konnte nicht gelesen werden. Versuche einen YouTube-Link oder einen direkten .mp3-Link.",
      ytAdsNote = "Hinweis: YouTube kann Werbung zeigen, die das Spiel unterbricht.",
      uploadLabel = "Oder nutze eine Datei von diesem Gerät",
      uploadButton = "Lied auswählen…",
      freeMusicLabel = "Keine Datei? Kostenlose Musik:",
      addOwn = "Link oder Datei verwenden"
    ),
    hotPotato = HotPotato(
      name = "Heiße Kartoffel",
      description = "Gib sie schnell weiter — und lass dich nicht damit erwischen, wenn die Musik stoppt!",
      instruction = "Reicht die Kartoffel — irgendeinen kleinen, weichen Gegenstand — im Kreis herum, solange die Musik spielt. Sie stoppt in einem zufälligen Moment, und wer sie dann hält, ist erwischt. Tippe auf „Nochmal spielen“ für die nächste Runde.",
      start = "Musik starten ▶",
      again = "Nochmal spielen",
      stop = "Stopp",
      passCue = "Weitergeben! 🥔",
      caughtCue = "Erwischt! 💥"
    ),
    activeGames = ActiveGames(
      name = "Bewegungsspiele",
      description = "Klassische Lauf- und Tobespiele für sofort — ohne Material, ohne Aufbau.",
      lava = ActiveGameRules(
        name = "Der Boden ist Lava",
        blurb = "Was du auch tust — berühr nicht den Boden.",
        howTitle = "So wird gespielt",
        steps = List(
          "Jemand ruft „der Boden ist Lava!“ — ab dieser Sekunde ist der Boden tabu.",
          "Alle bringen schnell ihre Füße vom Boden weg: aufs Sofa, ein Kissen, einen Stuhl.",
          "Wer den Boden berührt, scheidet aus. Wer als Letzter in Sicherheit bleibt, gewinnt die Runde."
        ),
        tipsTitle = "Macht es zu eurem Spiel",
        tips = List(
          "Legt vorher fest, welche Möbel sicher sind und was tabu ist.",
          "Verteilt Kissen als Trittsteine und versucht, durchs ganze Zimmer zu kommen, ohne aufzutreten.",
          "Sicherheit zuerst: räumt scharfe Ecken weg und klettert auf nichts, was umkippen kann."
        )
      ),
      tag = ActiveGameRules(
        name = "Fangen",
        blurb = "Einer ist der Fänger und jagt die anderen.",
        howTitle = "So wird gespielt",
        steps = List(
          "Wählt, wer fängt — ein kurzes Abzählen oder ein lautes „nicht ich!“ entscheidet.",
          "Der Fänger jagt die anderen und versucht, jemanden abzuschlagen.",
          "Wer abgeschlagen wird, ist der neue Fänger. Legt vorher die Grenzen des Spielfelds fest."
        ),
        tipsTitle = "Lustige Varianten",
        tips = List(
          "Versteinerungs-Fangen: Wer abgeschlagen ist, erstarrt, bis ein freier Mitspieler unter seinen Beinen durchkriecht.",
          "Ketten-Fangen: Jeder Gefangene fasst den Fänger an der Hand, und die Kette wird länger.",
          "Schatten-Fangen: Statt zu berühren, tritt der Fänger auf deinen Schatten — am besten bei Sonne."
        )
      ),
      hideSeek = ActiveGameRules(
        name = "Verstecken",
        blurb = "Einer sucht, alle anderen verstecken sich.",
        howTitle = "So wird gespielt",
        steps = List(
          "Eine Person ist der Sucher: Sie hält sich die Augen zu und zählt laut bis zwanzig.",
          "Alle anderen verstecken sich währenddessen.",
          "„Ich komme!“ — der Sucher sucht, bis er alle gefunden hat."
        ),
        tipsTitle = "Lustige Varianten",
        tips = List(
          "Sardinen: Nur einer versteckt sich, alle anderen suchen — wer ihn findet, quetscht sich heimlich dazu.",
          "Macht aus, wo man sich verstecken darf, damit niemand ewig in einer Ecke wartet, die keiner absucht.",
          "Wer zuletzt gefunden wird, sucht in der nächsten Runde."
        )
      ),
      redLight = ActiveGameRules(
        name = "Ochs am Berg",
        blurb = "Schleich dich nach vorn — und erstarre, wenn er sich umdreht.",
        howTitle = "So wird gespielt",
        steps = List(
          "Eine Person ist der Rufer und steht am anderen Ende, mit dem Rücken zu den anderen.",
          "Beim Spruch „eins, zwei, drei — Ochs am Berg!“ schleichen alle vor; danach dreht sich der Rufer blitzschnell um.",
          "Wer sich dann noch bewegt, muss zurück zum Start. Wer den Rufer zuerst berührt, gewinnt."
        ),
        tipsTitle = "Macht es zu eurem Spiel",
        tips = List(
          "Der Rufer kann mit dem Tempo spielen — langsam sprechen und sich dann plötzlich umdrehen, um hektische Füße zu erwischen.",
          "Probiert es in Zeitlupe oder auf einem Bein — das gibt noch mehr Gelächter.",
          "Am besten viel Platz draußen, aber ein langer Flur tut's auch."
        )
      )
    ),
    appTitle = "Tandu",
    tagline = "Eure gemeinsame Zeit",
    common = Common(
      back = "Zurück",
      playAgain = "Nochmal spielen",
      youWin = "Du gewinnst!",
      draw = "Unentschieden",
      player1 = "Spieler 1",
      player2 = "Spieler 2",
      confirm = "OK",
      close = "Schließen"
    ),
    home = Home(
      suggestActivity = "Vorschlagen!",
      suggestAnother = "Andere Idee",
      spinning = "Wird gewählt…",
      tools = "Werkzeuge",
      activities = "Aktivitäten",
      installApp = "App installieren"
    ),
    sides = Sides(
      play = "Spielen",
      print = "Drucken",
      playDesc = "Spiele und Ideen für gemeinsame Zeit",
      printDesc = "Arbeitsblätter und Hefte",
      alsoPrintable = "Auch zum Ausdrucken",
      alsoPlayable = "Auch zum Spielen",
      switchLabel = "Spielen oder drucken"
    ),
    filters = Filters(
      games = "Spiele",
      move = "Bewegung",
      learn = "Lernen",
      solo = "Solo",
      two = "Zwei",
      group = "3+",
      onTheGo = "Unterwegs",
      favourites = "Favoriten",
      addToFavourites = "Zu Favoriten hinzufügen",
      removeFromFavourites = "Aus Favoriten entfernen",
      noFavouritesYet = "Tippe auf den Stern bei einer Aktivität, um sie als Favorit zu speichern.",
      searchPlaceholder = "Aktivitäten suchen…",
      noMatches = "Keine Aktivitäten passen zu deiner Suche.",
      hide = "Aktivität ausblenden",
      unhide = "Aktivität anzeigen",
      showHidden = "Ausgeblendet"
    ),
    about = About(
      open = "Über",
      title = "Über Tandu",
      body = "Tandu ist ein kleiner Helfer, um etwas Lustiges mit den Kindern auszusuchen. Tippe auf „Aktivität vorschlagen\" für eine zufällige Idee oder stöbere in der Liste. Manche Spiele kannst du in der App spielen, andere sind Anregungen für Offline-Spaß — perfekt fürs Auto, das Sofa oder einen verregneten Nachmittag.",
      privacy = "Datenschutz"
    ),
    installHelp = InstallHelp(
      title = "Tandu zum Home-Bildschirm hinzufügen",
      body = "Öffne diese Seite auf iPhone oder iPad in Safari (andere Browser können sie nicht installieren), tippe unten auf „Teilen\" und wähle dann „Zum Home-Bildschirm\". Tandu öffnet sich danach wie eine normale App — im Vollbild und offline nutzbar."
    ),
    menu = Menu(
      open = "Menü",
      feedback = "Feedback senden",
      language = "Sprache",
      readAloud = "Vorlesen"
    ),
    mode = Mode(
      choose = "Wie möchtet ihr spielen?",
      inApp = "In der App spielen",
      offline = "Offline spielen",
      lichess = "Online spielen",
      external = "Online öffnen",
      p2p = "Auf zwei Geräten spielen",
      experimentalBadge = "Experimentell",
      experimentalWarning = "Dieser Modus ist experimentell und verbindet sich möglicherweise nicht zuverlässig."
    ),
    printable = Printable(
      print = "Drucken",
      blackAndWhite = "Schwarz-weiß",
      blackAndWhiteHint = "Gilt auch für alle anderen Ausdrucke",
      level = "Stufe",
      changeSettings = "Einstellungen ändern",
      ownSettings = "Eigene Einstellungen",
      pages = "Seiten",
      custom = "Eigene",
      answers = "Lösungen",
      enlarge = "Vorschau vergrößern",
      code = "Code",
      codeEdit = "Gib den Code einer gedruckten Seite ein, um dieselben Seiten noch einmal zu drucken",
      codeInvalid = "Ein Code hat 4 Buchstaben oder Ziffern, zum Beispiel 7K2Q.",
      pageOf = (i, n) => s"Seite $i von $n",
      howToPlay = "So wird gespielt",
      newPages = "Neue Seiten",
      bookCode = "Buchcode",
      bookCodeHint = "„Neue Seiten“ gibt dem ganzen Buch neue Seiten und einen Code, auf dem Umschlag. Um dieselben Seiten noch einmal zu drucken, gib den Code hier ein."
    ),
    timer = Timer(
      name = "Stoppuhr",
      description = "Wähle eine Dauer und zähle herunter, am Ende ertönt ein Ton",
      start = "Start",
      pause = "Pause",
      restart = "Neustart"
    ),
    paint = Paint(
      name = "Malen",
      description = "Male mit dem Finger – wähle eine Farbe und los",
      clear = "Löschen"
    ),
    offline = Offline(
      materials = Materials(
        paperPen = "Papier + Stift",
        printer = "Drucker",
        scissors = "Schere",
        laminatorOptional = "Laminiergerät (optional, zur Wiederverwendung)",
        deck52 = "52er-Kartendeck",
        chessBoard = "Schachbrett + Figuren",
        checkersBoard = "Damebrett + Steine",
        board = "eine ebene Fläche",
        none = "nichts — nur Fantasie"
      ),
      battleships = BattleshipsOff(
        printTitle = "Schiffe versenken — Bretter für zwei",
        ownLabel = "Meine Flotte",
        enemyLabel = "Gegnerische Gewässer",
        rules = Rules("So spielt man", List(
          "Zeichnet eure Flotte heimlich auf „Meine Flotte\" (überspringen, wenn die Schiffe schon gesetzt sind). Schiffe stehen waagerecht oder senkrecht; sie dürfen sich nicht berühren, auch nicht diagonal.",
          "Reihum ruft ihr Koordinaten (Buchstabe + Zahl). Markiert Treffer mit × und Fehlschüsse mit · auf „Gegnerische Gewässer\".",
          "Sag bei einem Treffer „Treffer\"; sobald das ganze Schiff fällt, sag „versenkt\".",
          "Wer zuerst die gesamte Flotte versenkt, gewinnt."
        )),
        modeAsk = "Wie wollt ihr Schiffe versenken spielen?",
        sheetRule = "Schiffe liegen waagrecht oder senkrecht und berühren sich nicht, auch nicht an den Ecken. Ruft abwechselnd ein Feld, zum Beispiel B3.",
        form = BattleshipsForm("Spielfeld", "Schiffe", "Schiffe schon gesetzt", "gesetzt", "Neu aufstellen", "Leicht", "Mittel", "Schwer")
      ),
      memory = MemoryOff(
        printTitle = "Memory — Karten ausschneiden",
        cutHint = "Blatt drucken, an den Linien ausschneiden, verdeckt mischen und spielen.",
        rules = Rules("So spielt man", List(
          "Karten mischen und verdeckt in einem Raster auslegen.",
          "Reihum: zwei Karten aufdecken. Passen sie, behalten und noch einmal; sonst wieder umdrehen.",
          "Wer am Ende die meisten Paare hat, gewinnt."
        )),
        form = MemoryForm("Paare", "Rückseite", "Neue Karten", "Memory — Kartenrückseiten", "Beidseitig drucken, an der langen Kante wenden.")
      ),
      hangman = HangmanOff(
        keeperTitle = "Wort für den, der das Handy hält",
        keeperHint = "Du hältst das Handy, schaust das Wort an und versteckst es. Die anderen raten Buchstaben und ihr zeichnet den Galgen auf Papier.",
        reveal = "Wort zeigen",
        hide = "Wort verstecken",
        tap = "Tippen zum Anzeigen",
        categorySetting = "Kategorie",
        categoryAny = "Beliebiges Wort",
        categoryAnimals = "Tiere",
        categoryFoods = "Essen",
        categoryCountries = "Länder",
        drawHint = "Pro falschem Buchstaben einen Körperteil ergänzen.",
        rules = Rules("So spielt man", List(
          "Jemand denkt sich ein Wort aus (oder das Handy wählt eins) und malt Striche auf Papier — einen pro Buchstabe.",
          "Die anderen raten Buchstaben. Treffer kommen auf die Striche; Fehler an den Rand.",
          "Jeder Fehler ergänzt einen Körperteil am Galgen.",
          "Ihr gewinnt, wenn das Wort vor der Figur fertig ist; sonst Niederlage."
        )),
        gallowsTitle = "Wie man den Galgen zeichnet"
      ),
      chess = ChessOff(
        rules = Rules("So spielt man", List(
          "Zwei Spieler. Weiß zieht zuerst; abwechselnd ein Zug.",
          "Du gewinnst durch Schachmatt am gegnerischen König.",
          "Ein angegriffener König steht „im Schach\" — der nächste Zug muss das Schach aufheben.",
          "Keine legalen Züge und kein Schach: Patt (Remis)."
        )),
        pieces = Rules("Wie die Figuren ziehen", List(
          "Bauer: ein Feld vor; zwei vom Startfeld. Schlägt diagonal ein Feld.",
          "Springer: L-Form — zwei und eins, überspringt Figuren.",
          "Läufer: beliebig viele Felder diagonal.",
          "Turm: beliebig viele Felder gerade.",
          "Dame: beliebig viele Felder in jede Richtung.",
          "König: ein Feld in jede Richtung."
        )),
        specials = Rules("Sonderzüge", List(
          "Rochade: König zieht zwei Felder zu einem Turm, der Turm springt auf die andere Seite. Erlaubt, wenn keine der Figuren gezogen hat, dazwischen frei ist und der König nicht durch ein Schachfeld läuft.",
          "En passant: ein Bauer, der gerade zwei Felder gezogen hat, kann von einem benachbarten gegnerischen Bauern geschlagen werden — nur im nächsten Zug.",
          "Umwandlung: ein Bauer auf der letzten Reihe wird Dame (oder Turm/Läufer/Springer)."
        )),
        printTitle = "Schach — wie die Figuren ziehen",
        lichessLabel = "Lichess öffnen"
      ),
      ticTacToe = TicTacToeOff(
        rules = Rules("So spielt man", List(
          "Zeichnet ein 3×3-Gitter auf Papier.",
          "Reihum X oder O in ein leeres Feld setzen.",
          "Wer zuerst drei in einer Reihe hat — waagerecht, senkrecht oder diagonal — gewinnt."
        )),
        gomokuTipTitle = "Schon zu einfach?",
        gomokuTip = "Probiert Gomoku: größeres Gitter, fünf in einer Reihe. Gleiche Idee, viel spannender."
      ),
      fourInARow = FourInARowOff(
        rules = Rules("So spielt man", List(
          "Nehmt ein gedrucktes Spielfeld oder zeichnet ein Gitter, 7 Kästchen breit und 6 hoch.",
          "Reihum eine Spalte wählen. Euer Zeichen (X oder O) kommt in das unterste freie Feld dieser Spalte – als würde es nach unten fallen.",
          "Wer zuerst vier in einer Reihe hat – waagerecht, senkrecht oder diagonal – gewinnt.",
          "Ist das Gitter voll ohne Viererreihe, ist es unentschieden."
        ))
      ),
      solitaire = SolitaireOff(
        rules = Rules("Klondike — so spielt man", List(
          "Sieben Tableau-Spalten austeilen: 1, 2, 3, 4, 5, 6, 7 Karten. Oberste Karte offen.",
          "Der Rest ist der Stock; eine (oder drei) Karte auf den Talon umdrehen.",
          "Auf dem Tableau absteigend in wechselnden Farben aufbauen. Sequenzen am Stück bewegen. Leere Spalten beginnt ein König.",
          "Die Fundamente pro Farbe aufsteigend vom Ass bis König. Gewonnen, wenn alle vier voll sind."
        )),
        setupExample = "Anfangsaufstellung"
      ),
      categories = CategoriesOff(
        printTitle = "Stadt-Land-Fluss — Blatt",
        categoriesLabel = "Kategorie",
        scoresLabel = "Punkte",
        totalLabel = "Gesamt",
        curatedNote = "Ein Buchstabe pro Spalte. Tragt in jede Kategorie ein Wort ein, das mit diesem Buchstaben beginnt.",
        rules = Rules("So spielt man", List(
          "Tippt in jeder Runde unten auf Neue Runde für einen Buchstaben. Jeder schreibt ihn oben in die nächste leere Spalte.",
          "Stellt einen Timer (etwa 3 Minuten). Jeder versucht, pro Kategorie ein Wort mit diesem Buchstaben zu schreiben.",
          "Wenn die Zeit um ist, vergleicht: ein Punkt pro einzigartiger Antwort; haben zwei Spieler dasselbe geschrieben, gibt es keinen Punkt.",
          "Spielt alle Spalten. Zählt die Punkte in der Zeile Gesamt zusammen; wer am meisten hat, gewinnt."
        )),
        form = CategoriesForm("Kategorien", "Standard", "Gemischt", "Runden", "Andere Kategorien")
      ),
      checkers = CheckersOff(
        rules = Rules("So spielt man", List(
          "Jeder Spieler hat 12 Steine auf den dunklen Feldern der hintersten drei Reihen.",
          "Bewegt diagonal nach vorn auf ein leeres dunkles Feld. Schlagt, indem ihr über einen benachbarten Gegner auf das leere Feld dahinter springt.",
          "Schlagzwang; mehrfache Sprünge gehören zum gleichen Zug.",
          "Auf der Grundlinie wird der Stein zur Dame — sie zieht und schlägt in beide Richtungen.",
          "Gewonnen, wenn alle gegnerischen Steine geschlagen sind oder der Gegner nicht ziehen kann."
        )),
        lichessLabel = "lidraughts öffnen"
      ),
      sudoku = SudokuOff(
        printTitle = "Sudoku",
        sheetHint = "Druckt das Blatt aus, schnappt euch einen Stift und löst los. Schaltet Lösungen ein, dann kommen sie ans Ende.",
        form = SudokuForm(
          size = "Größe",
          symbols = "Symbole",
          symbolsShapes = "Formen",
          symbolsDigits = "Ziffern",
          level = "Schwierigkeit",
          perPage = "Rätsel pro Seite"
        ),
        rules = Rules("So wird gespielt", List(
          "Füllt das Gitter so aus, dass jede Reihe, jede Spalte und jeder 3×3-Block die Ziffern 1–9 jeweils genau einmal enthält.",
          "Die vorgegebenen Zahlen sind fest. Tragt kleine Kandidatennotizen ein, wenn ihr unsicher seid.",
          "Arbeitet per Ausschluss: passt nur eine Ziffer in ein Feld, ist sie die Lösung."
        ))
      ),
      maze = MazeOff(
        printTitle = "Labyrinthe — hilf der Maus zum Käse",
        sheetHint = "Druckt das Blatt aus und malt mit einem Stift einen Weg von der Maus zum Käse. Durch jedes Labyrinth führt ein Weg.",
        form = MazeForm(
          size = "Größe",
          loops = "Schleifen",
          loopsOff = "Keine",
          loopsFew = "Einige",
          loopsMany = "Viele",
          perPage = "Labyrinthe pro Seite",
          style = "Stil",
          styleWinding = "Verschlungen",
          styleBalanced = "Ausgewogen",
          styleBranchy = "Verzweigt",
          shapes = "Formen",
          shapeAll = "Alle",
          shapeSquare = "Quadrat",
          shapeCircle = "Kreis",
          shapeHex = "Sechseck"
        ),
        rules = Rules("So wird gespielt", List(
          "Starte bei der Maus 🐭 und finde den Weg zum Käse 🧀.",
          "Wände kann man nicht überqueren — folge nur den offenen Gängen.",
          "Sackgasse? Geh zurück und versuch eine andere Abzweigung."
        ))
      ),
      dotToDot = DotToDotOff(
        printTitle = "Punkte verbinden — von 1 bis zum Ende",
        sheetHint = "Druckt das Blatt aus und verbindet die Punkte mit einem Stift, beginnend bei 1. Verbindet zum Schluss den letzten Punkt wieder mit der 1, um das Bild zu vollenden.",
        rules = Rules("So wird gespielt", List(
          "Finde den Punkt mit der Nummer 1 und ziehe eine Linie zur 2, dann zur 3 und so weiter.",
          "Beim letzten Punkt angekommen, verbinde ihn wieder mit Punkt 1.",
          "Ein Bild erscheint — male es aus, wenn du magst!"
        ))
      ),
      wordSearch = WordSearchOff(
        printTitle = "Wortsuche — finde die versteckten Wörter",
        sheetHint = "Druckt das Blatt aus und kreist jedes gefundene Wort ein. Die Wortliste steht unter dem Gitter.",
        wordsLabel = "Finde diese Wörter",
        form = WordSearchForm(
          perPage = "Rätsel pro Seite",
          size = "Größe",
          words = "Wörter",
          directions = "Richtungen",
          diagonal = "Diagonal",
          backwards = "Rückwärts"
        ),
        rules = Rules("So wird gespielt", List(
          "Jedes Wort aus der Liste ist im Buchstabengitter versteckt.",
          "Die Wörter verlaufen gerade — waagerecht, senkrecht oder diagonal, manchmal rückwärts.",
          "Kreise jedes gefundene Wort ein und streiche es von der Liste."
        ))
      ),
      guideRobot = GuideRobotOff(
        printTitle = "Führe den Roboter",
        sheetHint = "Druckt das Blatt aus. Schreibt die Befehle, die den Roboter zum Ziel führen, oder folgt einem Programm und markiert, wo der Roboter stehen bleibt.",
        writeLabel = "Schreibe das Programm",
        form = GuideRobotForm(
          tasks = "Aufgaben",
          taskWrite = "Schreibe das Programm",
          taskStop = "Wo hält er an?",
          perPage = "Felder pro Seite",
          size = "Größe",
          commands = "Befehle",
          arrows = "Pfeile",
          turns = "Drehungen",
          walls = "Wände",
          star = "Erst einen ⭐ sammeln",
          length = "Programmlänge",
          keyForward = "vorwärts",
          keyLeft = "links drehen",
          keyRight = "rechts drehen",
          stopLabel = "Markiere, wo der Roboter stehen bleibt"
        ),
        rules = Rules("So wird gespielt", List(
          "Der Roboter 🤖 startet im Gitter. Jedes Feld zeigt, welche Befehle gelten.",
          "Pfeile (↑ ↓ ← →): ein Feld pro Pfeil.",
          "Drehungen: ↑ vorwärts, ↺ links drehen, ↻ rechts drehen. Der kleine Pfeil zeigt, wohin der Roboter schaut.",
          "Schreibe das Programm: Fahr den Roboter zum Ziel 🏁, zuerst über den Stern ⭐, wenn es einen gibt. Wände 🧱 versperren den Weg.",
          "Wo hält er an? Folge dem gedruckten Programm und markiere das Feld, auf dem der Roboter stehen bleibt."
        ))
      ),
      seekAndFind = SeekAndFindOff(
        printTitle = "Wimmelbild — finde und kreise ein",
        countPrintTitle = "Wimmelbild — zähle und kreise ein",
        sheetHint = "Druckt ein Blatt aus und kreist alle Bilder aus der Liste ein — oder zählt sie und kreist die richtigen Zahlen ein.",
        findLabel = "Finde und kreise ein:",
        countLabel = "Zähle jedes Bild und kreise die richtige Zahl ein:",
        countSheetName = "Zählen",
        form = SeekAndFindForm(
          task = "Aufgabe",
          taskFind = "Finden und einkreisen",
          taskCount = "Zählen",
          theme = "Thema",
          themeAll = "Alle",
          kinds = "Bildsorten",
          perKind = "Wie viele von jeder Sorte",
          extras = "Andere Bilder",
          layout = "Anordnung",
          tidy = "Ordentlich",
          mixed = "Gemischt",
          wild = "Wild",
          lookAlikes = "Ähnliche Bilder",
          showCounts = "Anzahl der gesuchten Bilder zeigen",
          answer = "Antwort",
          answerCircle = "Zahl einkreisen",
          answerWrite = "Zahl schreiben",
          countWriteTitle = "Wimmelbild — zähle und schreibe",
          countWriteLabel = "Zähle jedes Bild und schreibe die Zahl in das Kästchen:"
        ),
        rules = Rules("So wird gespielt", List(
          "Schau dir die Liste oben auf dem Blatt an.",
          "Finde jedes Bild aus der Liste in der Szene und kreise es ein.",
          "Auf dem Zählblatt zählst du jede Bildsorte und kreist die richtige Zahl daneben ein."
        ))
      )
    ),
    ticTacToe = TicTacToe(
      name = "Tic-Tac-Toe",
      description = "Der Klassiker 3 in einer Reihe oder Gomoku 5 in einer Reihe.",
      turn = "Zug",
      wins = "gewinnt!",
      chooseVariant = "Spiel wählen",
      changeVariant = "Spiel wechseln",
      classic = TttVariant("Klassisch", "3×3 Brett, 3 in einer Reihe. Schnell und einfach."),
      gomoku = TttVariant("Gomoku", "10×10 Brett, 5 in einer Reihe. Anspruchsvollere Strategie."),
      form = TttForm("Spiel", "Tic-Tac-Toe (3×3)", "Gomoku (fünf in einer Reihe)", "Spielfelder pro Seite", "Spielfeld", counted("Spielfeld", "Spielfelder"))
    ),
    rollAndDraw = RollAndDraw(
      name = "Würfeln und malen",
      theme = "Thema",
      roll = "Wurf",
      note = "Würfle einmal für jede Reihe und male den Teil mit derselben Zahl. Dann würfle noch einmal für die nächste Reihe!",
      newChart = "Neue Tabellen",
      rows = RollRows("Körper", "Augen", "Mund", "Arme", "Beine", "Oben drauf"),
      monster = RollTheme("Monster", "Würfle ein Monster", "Male hier dein Monster", "Mein Monster heißt"),
      robot = RollTheme("Roboter", "Würfle einen Roboter", "Male hier deinen Roboter", "Mein Roboter heißt"),
      alien = RollTheme("Außerirdischer", "Würfle einen Außerirdischen", "Male hier deinen Außerirdischen", "Mein Außerirdischer heißt"),
      rules = Rules("So wird gespielt", List(
        "Du brauchst einen Würfel, einen Bleistift und Buntstifte. Jedes Kind bekommt ein Blatt.",
        "Würfle für die erste Reihe, den Körper. Suche die Spalte mit gleich vielen Punkten und male diesen Körper in den großen Rahmen.",
        "Würfle für jede nächste Reihe wieder und male diesen Teil dazu.",
        "Die grauen gestrichelten Formen zeigen nur, wo ein Teil am Körper sitzt. Male sie nicht.",
        "Zum Schluss malst du dein Wesen bunt an und gibst ihm einen Namen."
      ))
    ),
    dotsAndBoxes = DotsAndBoxes(
      name = "Käsekästchen",
      note = "Verbindet abwechselnd zwei benachbarte Punkte. Wer ein Kästchen schließt, schreibt seinen Anfangsbuchstaben hinein und ist noch einmal dran. Die meisten Kästchen gewinnen.",
      rules = Rules("So wird gespielt", List(
        "Jeder braucht einen Stift (am besten in zwei Farben). 2 Spieler.",
        "Zeichnet abwechselnd einen Strich zwischen zwei benachbarten Punkten, waagerecht oder senkrecht (nicht schräg).",
        "Schließt dein Strich die vierte Seite eines Kästchens, schreib deinen Anfangsbuchstaben hinein und zeichne noch einen Strich.",
        "Sind alle Kästchen zu, zählt sie. Wer mehr hat, gewinnt."
      ))
    ),
    paperSoccer = PaperSoccer(
      name = "Papierfußball",
      field = "Spielfeld",
      note = "Zeichne einen Strich zu einem Nachbarpunkt (auch schräg). Nie auf einem Strich und nie am Rand entlang. Ball auf einem benutzten Punkt oder am Rand: noch einmal. Triff ins andere Tor. Kein Zug mehr: verloren.",
      rules = Rules("So wird gespielt", List(
        "Der Ball startet am großen Punkt. Zieh ihn einen Punkt weiter, in eine der 8 Richtungen.",
        "Zeichne nie auf einem Strich, der schon da ist, und nie am Rand entlang.",
        "Bleibt der Ball auf einem Punkt mit einem Strich oder am Rand stehen, bist du noch einmal dran.",
        "Triff ins Tor des anderen Spielers. Wer nicht mehr ziehen kann, verliert."
      ))
    ),
    fourInARow = FourInARow(
      name = "Vier in einer Reihe",
      description = "Wirf Steine ein und bilde vor deinem Gegner eine Viererreihe.",
      turn = "Zug",
      wins = "gewinnt!",
      chooseOpponent = "Gegen wen spielst du?",
      changeOpponent = "Gegner wechseln",
      friend = TttVariant("Zwei Spieler", "Abwechselnd auf einem Gerät spielen."),
      computer = TttVariant("Gegen den Computer", "Spiel allein gegen den Computer."),
      you = "Du",
      thinking = "Der Computer denkt nach…",
      computerWins = "Der Computer gewinnt!"
    ),
    battleships = Battleships(
      name = "Schiffe versenken",
      description = "Versenke die Flotte des Gegners auf einem 10×10-Raster.",
      yourTurn = "Du bist dran",
      fireAt = "Tippe ein Feld auf dem gegnerischen Brett an, um zu schießen.",
      hit = "Treffer!",
      miss = "Daneben.",
      sunk = "Schiff versenkt!",
      allSunk = "Flotte versenkt!",
      showMyBoard = "Mein Brett zeigen",
      hideMyBoard = "Mein Brett verbergen",
      enemyBoard = "Gegnerisches Gewässer",
      endTurn = "Zug beenden",
      p2p = BattleshipsP2P(
        title = "Auf zwei Geräten spielen",
        intro = "Verbindet zwei Handys, um mit verborgenen Brettern zu spielen. Ein Gerät erstellt das Spiel, das andere tritt mit demselben Code bei.",
        create = "Spiel erstellen",
        join = "Beitreten",
        connect = "Verbinden",
        shareCode = "Diesen Code mit dem anderen Gerät teilen",
        enterCode = "Code vom anderen Gerät eingeben",
        waiting = "Warte auf das andere Gerät…",
        yourTurn = "Du bist dran",
        opponentTurn = "Gegner ist dran",
        waitingShot = "Warte auf seinen Schuss…",
        waitingResolve = "Warte auf das Ergebnis…",
        youWin = "Du gewinnst!",
        youLose = "Du verlierst."
      )
    ),
    wordAssociation = WordAssociation(
      name = "Wortassoziation",
      description = "Sag das erste Wort, das dir einfällt.",
      hint = "Reihum. Jeder sagt das erste Wort, das ihm zum vorherigen einfällt.",
      nextWord = "Neues Wort"
    ),
    categoriesGame = Categories(
      name = "Kategorien",
      description = "Nenne Dinge aus einer Kategorie, alle mit einem vorgegebenen Anfangsbuchstaben.",
      hint = "Reihum. Wer stockt oder wiederholt, verliert die Runde.",
      next = "Neue Runde",
      startingWith = "mit dem Buchstaben"
    ),
    solitaire = Solitaire(
      name = "Solitär",
      description = "Das klassische Kartenspiel für eine Person.",
      undo = "Rückgängig",
      newGame = "Neues Spiel"
    ),
    memory = Memory(
      name = "Memory",
      description = "Finde die passenden Paare. Reihum.",
      turn = "Zug",
      wins = "gewinnt!",
      chooseVariant = "Größe wählen",
      changeVariant = "Größe ändern",
      easy = MemoryVariant("Leicht", "6 Paare — kurze Runde."),
      medium = MemoryVariant("Mittel", "8 Paare — echtes Spiel."),
      hard = MemoryVariant("Schwer", "12 Paare — für scharfe Augen.")
    ),
    hangman = Hangman(
      name = "Galgenmännchen",
      description = "Errate das Wort, Buchstabe für Buchstabe.",
      livesLeft = "Leben:",
      newWord = "Neues Wort",
      youWon = "Geschafft!",
      youLost = "Keine Versuche mehr."
    ),
    checkers = Checkers(
      name = "Dame",
      description = "Schlage alle Steine des Gegners oder blockiere ihn.",
      turn = "Zug"
    ),
    chess = Chess(
      name = "Schach",
      description = "Das klassische Strategiespiel.",
      turn = "Zug",
      check = "Schach!"
    ),
    twentyQuestions = TwentyQuestions(
      name = "20 Fragen",
      description = "Eine Person denkt sich eine Sache aus. Die anderen haben 20 Ja/Nein-Fragen, um sie zu erraten.",
      hint = "Wortgeber: Tippe „Zeigen\", schau das Wort an und versteck es wieder. Tippe „Gefragt!\" bei jeder Frage.",
      hidden = "🤫 versteckt",
      reveal = "Zeigen",
      hide = "Verstecken",
      questionsLeft = "Fragen übrig:",
      askedOne = "Gefragt!",
      undo = "−1",
      outOfQuestions = "Keine Fragen mehr! Jetzt raten.",
      newWord = "Neues Wort"
    ),
    storyBuilding = StoryBuilding(
      name = "Geschichte bauen",
      description = "Erfindet zusammen eine Geschichte, Stück für Stück.",
      hint = "Keine App-Hilfe — nur Regeln. Reihum, und schaut, wohin die Geschichte führt.",
      howTitle = "So geht's",
      step1 = "Jemand beginnt mit einem Stück — einem Wort oder einem Satz.",
      step2 = "Reihum hängt jede:r ein weiteres Stück an, das die Geschichte fortsetzt.",
      step3 = "Versucht, dass es Sinn ergibt. Lacht, wenn nicht.",
      variantsTitle = "Wählt die Einheit",
      variantWord = "Ein Wort pro Person — schnell, chaotisch, ideal für kurze Runden.",
      variantSentence = "Ein Satz pro Person — langsamer, dafür wird daraus eine längere Geschichte."
    ),
    lastLetter = LastLetter(
      name = "Letzter Buchstabe",
      description = "Jedes Wort beginnt mit dem letzten Buchstaben des vorigen.",
      hint = "Reihum. Sag ein Wort, das mit dem letzten Buchstaben des vorigen beginnt. Keine Wiederholungen.",
      newLetter = "Neuer Buchstabe"
    ),
    wouldYouRather = WouldYouRather(
      name = "Lieber so oder so?",
      description = "Wähle zwischen zwei verrückten Möglichkeiten — und sag warum.",
      hint = "Lest beide. Jeder wählt eine aus und sagt warum. Keine falschen Antworten.",
      prefix = "Was wäre dir lieber:",
      or = "oder",
      next = "Neues Dilemma"
    ),
    dice = Dice(
      name = "Virtuelle Würfel",
      description = "Würfle, wenn die echten weg sind",
      roll = "Würfeln",
      dice = "Würfel",
      sides = "Seiten",
      lastRolls = "Letzte Würfe",
      total = "Summe"
    ),
    sudoku = Sudoku(
      name = "Sudoku",
      description = "Füllt das 9×9-Gitter so, dass jede Reihe, Spalte und Box 1–9 enthält.",
      chooseVariant = "Schwierigkeit wählen",
      changeVariant = "Schwierigkeit ändern",
      newGame = "Neues Spiel",
      undo = "Rückgängig",
      pencil = "Notiz",
      assist = "Hilfe",
      emoji4 = SudokuVariant("Bilder 4×4", "Vier Bilder — perfekt für kleine Knobler."),
      emoji6 = SudokuVariant("Bilder 6×6", "Sechs Bilder — eine Stufe höher."),
      easy = SudokuVariant("Leicht", "Mehr Hinweise — sanfter Einstieg."),
      medium = SudokuVariant("Mittel", "Weniger Hinweise — echte Herausforderung."),
      hard = SudokuVariant("Schwer", "Wenige Hinweise — für Profis.")
    ),
    minesweeper = Minesweeper(
      name = "Minesweeper",
      description = "Räume das Feld, ohne auf eine Mine zu treten.",
      chooseVariant = "Größe wählen",
      changeVariant = "Größe ändern",
      newGame = "Neues Spiel",
      playing = "Pass auf, wohin du trittst…",
      youWon = "Geschafft!",
      youLost = "Bumm!",
      revealMode = "Aufdecken",
      flagMode = "Flagge",
      easy = MinesweeperVariant("Leicht", "9×9 mit 10 Minen."),
      medium = MinesweeperVariant("Mittel", "12×12 mit 25 Minen."),
      hard = MinesweeperVariant("Schwer", "16×12 mit 40 Minen.")
    ),
    dotToDot = DotToDot(
      name = "Punkte verbinden",
      description = "Verbinde die nummerierten Punkte und entdecke ein Bild.",
      instruction = "Tippe die Punkte der Reihe nach an, beginnend bei 1 — ein Bild erscheint.",
      won = "Du hast das Bild entdeckt! ✨",
      newGame = "Neues Bild",
      form = DotForm(
        dots = "Punkte",
        upTo15 = "Bis 15",
        upTo30 = "Bis 30",
        upTo45 = "Bis 45",
        scene = "Szene",
        themes = DotThemes(
          sea = "Unter Wasser",
          farm = "Auf dem Bauernhof",
          forest = "Im Wald",
          jungle = "Im Dschungel",
          space = "Im Weltall",
          garden = "Im Garten",
          town = "In der Stadt",
          sky = "Am Himmel",
          winter = "Winter",
          dinosaurs = "Dinosaurier"
        ),
        perPage = "Bilder pro Seite",
        presetEasy = "Leicht",
        presetMedium = "Mittel",
        presetHard = "Schwer",
        newSheet = "Neues Blatt"
      )
    ),
    letterTracing = LetterTracing(
      name = "Schreiben üben",
      description = "Buchstaben und Zahlen nachspuren.",
      instruction = "Fahre die graue Form mit dem Finger nach.",
      previous = "Zurück",
      next = "Weiter",
      upper = "Große Buchstaben",
      lower = "Kleine Buchstaben",
      numbers = "Zahlen",
      random = "Zufällig",
      printTitle = "Schreiben üben — Arbeitsblatt",
      form = TraceForm(
        what = "Was schreiben",
        ownText = "Eigener Text",
        text = "Text",
        placeholder = "z. B. A-, m-p, Ola",
        pairs = "Paare (Aa)",
        pictureWords = "Bildwörter",
        guide = "Hilfe",
        trace = "Nachspuren",
        fade = "Immer weniger",
        write = "Schreiben",
        size = "Größe",
        big = "Groß",
        medium = "Mittel",
        small = "Klein",
        cols2 = "2 Spalten",
        random = "Zufällige Reihenfolge",
        presetEasy = "Leicht",
        presetMedium = "Mittel",
        presetHard = "Schwer",
        newSheet = "Neues Blatt"
      )
    ),
    seekAndFind = SeekAndFind(
      name = "Wimmelbild",
      description = "Entdecke die versteckten Bilder im großen Gewimmel.",
      seekMode = "Finde alle",
      seekModeDesc = "Tippe jedes Bild aus der Liste an.",
      countMode = "Wie viele?",
      countModeDesc = "Zähle die Bilder und wähle die Zahl.",
      instruction = "Finde und tippe alle Bilder aus der Liste oben an.",
      countInstruction = "Zähle genau und tippe dann auf die richtige Zahl.",
      howMany = "Wie viele {} siehst du?",
      won = "Du hast alle gefunden! 👀",
      countWon = "Richtig! 🎉",
      newGame = "Neue Szene",
      easy = "Leicht",
      medium = "Mittel",
      hard = "Schwer"
    ),
    maze = Maze(
      name = "Labyrinth",
      description = "Hilf der Maus, den Käse zu finden.",
      instruction = "Wische oder zieh, um die Maus zum Käse zu führen — Pfeiltasten gehen auch.",
      won = "Du hast den Käse gefunden! 🧀",
      clearPath = "Weg löschen",
      newGame = "Neues Labyrinth",
      easy = MazeVariant("Leicht", "10×10 mit sanften Schleifen."),
      medium = MazeVariant("Mittel", "16×16, ein Weg hindurch."),
      hard = MazeVariant("Schwer", "24×24, ein echtes Labyrinth.")
    ),
    wordSearch = WordSearch(
      name = "Wortsuche",
      description = "Finde die versteckten Wörter im Gitter.",
      instruction = "Zieh über die Buchstaben, um ein Wort zu markieren — waagerecht, senkrecht oder diagonal.",
      foundLabel = "Gefunden",
      won = "Du hast alle gefunden! 🔍",
      newGame = "Neues Gitter",
      easy = WordSearchVariant("Leicht", "8×8, 6 Wörter, waagerecht und senkrecht."),
      medium = WordSearchVariant("Mittel", "11×11, 8 Wörter, mit Diagonalen."),
      hard = WordSearchVariant("Schwer", "13×13, 10 Wörter, in alle Richtungen.")
    ),
    guideRobot = GuideRobot(
      name = "Führe den Roboter",
      description = "Programmiere die Pfeile und bring den Roboter ins Ziel.",
      instruction = "Tippe auf die Pfeile, um einen Weg zu bauen, dann drücke Los, um den Roboter zu starten.",
      instructionTurns = "Tippe auf Vorwärts und die Drehtasten, um den Roboter zu lenken, dann drücke Los.",
      programLabel = "Dein Programm",
      emptyProgram = "Tippe unten auf die Pfeile, um Schritte hinzuzufügen.",
      run = "Los ▶",
      undo = "Zurück",
      clear = "Löschen",
      starHint = "Fahr über den Stern ⭐, bevor du das Ziel 🏁 erreichst.",
      won = "Der Roboter hat es geschafft! 🤖",
      crashed = "Bumm! Der Roboter ist gegen eine Wand gefahren. Versuch es nochmal.",
      missed = "Der Roboter hat das Ziel nicht erreicht. Versuch es nochmal.",
      missedStar = "Hol erst den Stern ⭐! Versuch es nochmal.",
      tryAgain = "Nochmal versuchen",
      newGame = "Neues Rätsel",
      easy = GuideRobotVariant("Leicht", "5×5, freier Weg zum Ziel."),
      medium = GuideRobotVariant("Mittel", "6×6 mit Wänden zum Ausweichen."),
      hard = GuideRobotVariant("Schwer", "6×6 — hol den Stern, dann das Ziel.")
    ),
    wordBuilder = WordBuilder(
      name = "Lesen & Schreiben",
      description = "Wörter bilden und das passende Bild auswählen.",
      easy = WordBuilderLevel("Leicht", "Kurze Wörter, keine zusätzlichen Buchstaben."),
      medium = WordBuilderLevel("Mittel", "Längere Wörter, ein paar zusätzliche Buchstaben."),
      hard = WordBuilderLevel("Schwer", "Lange Wörter mit zusätzlichen Buchstaben."),
      correct = "Super!",
      nextWord = "Nächstes Wort",
      skip = "Überspringen",
      printTitle = "Lesen & Schreiben — Arbeitsblatt",
      form = WordForm(
        types = "Seitenarten",
        words = "Wörter",
        short = "Kurz",
        medium = "Mittel",
        long = "Lang",
        caps = "Großbuchstaben",
        mix = "Arten auf einer Seite mischen",
        newSheet = "Neue Wörter",
        spell = WordPageText("Schreib das Wort", "Schreib mit den Buchstaben das Wort zum Bild."),
        missing = WordPageText("Fehlende Buchstaben", "Schreib die fehlenden Buchstaben. Die nötigen Buchstaben stehen unter jedem Wort."),
        read = WordPageText("Lies und kreise ein", "Lies das Wort. Kreise sein Bild ein."),
        matchUp = WordPageText("Verbinde", "Verbinde jedes Wort mit seinem Bild."),
        secret = WordPageText("Geheimwort", "Schreib den ersten Buchstaben jedes Bildes. Mal das Wort, das herauskommt."),
        cross = WordPageText("Bilderrätsel", "Schreib den Namen jedes Bildes ins Gitter. → waagerecht, ↓ senkrecht."),
        draw = "mal es"
      )
    ),
    mathPractice = MathPractice(
      name = "Rechnen üben",
      description = "Zählen, vergleichen, addieren und subtrahieren.",
      easy   = MathPracticeLevel("Leicht",  "Zählen und vergleichen mit Bildern, bis 10."),
      medium = MathPracticeLevel("Mittel",  "Addieren und subtrahieren bis 10."),
      hard   = MathPracticeLevel("Schwer",  "Bis 20 mit fehlender Zahl."),
      howMany = "Wie viele?",
      pickGroup = "Wähle die passende Gruppe",
      correct = "Super!",
      nextProblem = "Weiter",
      skip = "Überspringen",
      printTitle = "Rechnen — Arbeitsblatt",
      printHint = "Wähle die Seitenarten und die Zahlen, dann drucke.",
      plus = "plus",
      minus = "minus",
      equals = "ist gleich",
      whatNumber = "welche Zahl",
      compare = "ist größer oder kleiner als",
      form = MathForm(
        types = "Seitenarten",
        numbers = "Zahlen bis",
        crossing = "Zehnerübergang",
        pictures = "Bilder",
        upTo = "Bis",
        start = "START",
        newSheet = "Neue Aufgaben",
        practice = MathPageText("Übungen", "Schreibe die Ergebnisse auf."),
        word = MathPageText("Geheimwort", "Rechne jede Aufgabe. Suche das Ergebnis im Schlüssel und schreibe seinen Buchstaben in das Kästchen."),
        pyramids = MathPageText("Zahlenmauern", "Jeder Stein ist die Summe der zwei Steine darunter. Fülle die leeren Steine aus."),
        path = MathPageText("Rechenlabyrinth", "Zeichne eine Linie vom START zur Fahne. Durch ein Tor darfst du nur, wenn seine Aufgabe die Zahl im Kreis ergibt."),
        pathPictures = "Zeichne eine Linie vom START zur Fahne. Durch ein Tor darfst du nur, wenn darin so viele Dinge sind, wie die Zahl im Kreis zeigt.",
        practicePictures = "Zähle und schreibe die Ergebnisse auf. Bei Minus streiche zuerst so viele Dinge durch.",
        scales = MathPageText("Waagen", "Beide Seiten wiegen gleich viel. Schreibe das fehlende Gewicht auf.")
      )
    ),
    clock = Clock(
      name = "Uhr",
      description = "Lerne, die Uhr zu lesen.",
      matchName = "Lies die Uhr",
      matchDesc = "Verbinde analog und digital, im Viertelstundentakt.",
      todName = "Tageszeit",
      todDesc = "Benenne die Tageszeit anhand der Uhrzeit.",
      formatLabel = "Uhr",
      format12 = "12-Stunden",
      format24 = "24-Stunden",
      whatTime = "Wie spät ist es?",
      pickClock = "Wähle die passende Uhr",
      partOfDay = "Welche Tageszeit?",
      morning = "Morgen",
      afternoon = "Nachmittag",
      evening = "Abend",
      night = "Nacht",
      correct = "Gut gemacht!",
      next = "Weiter",
      skip = "Überspringen"
    ),
    reading = Reading(
      name = "Lesezeit",
      description = "Lest gemeinsam einen Klassiker.",
      hint = "Unten findet ihr einige Inspirationen.",
      search = "Suchen",
      freeEbook = "E-Book",
      bandTots = "0–3 Jahre",
      bandPicture = "3–6 Jahre",
      bandChapter = "5–9 Jahre",
      bandOlder = "8+ Jahre"
    ),
    memoryChain = MemoryChain(
      name = "Gedächtniszug",
      description = "Wiederhole die ganze Liste und füge eine Sache hinzu.",
      hint = "Reihum. Jeder wiederholt der Reihe nach alles bisher Gesagte und fügt eine neue Sache hinzu. Wer die Kette unterbricht, scheidet aus.",
      newTheme = "Neues Thema"
    ),
    iSpy = ISpy(
      name = "Ich sehe was",
      description = "Entdecke etwas in der Nähe und gib einen Hinweis.",
      hint = "Ein Suchspiel — am besten mit Dingen, die ihr alle gerade sehen könnt.",
      howTitle = "So wird gespielt",
      step1 = "Ein Spieler wählt heimlich etwas, das alle sehen können.",
      step2 = "Er gibt einen Hinweis, zum Beispiel „Ich sehe etwas Rotes“.",
      step3 = "Die anderen raten laut. Wer zuerst richtig liegt, ist als Nächstes dran.",
      tipsTitle = "Hinweis-Ideen",
      tip1 = "Nach Farbe, Form, Größe oder Material.",
      tip2 = "Oder nach dem ersten Buchstaben: „…etwas mit B“."
    ),
    workbook = Workbook(
      name = "Rätselheft",
      bannerTitle = "Rätselheft drucken",
      bannerSubtitle = "Jedes Mal ein frisches Heft voller Aufgaben – auswählen, drucken, losspielen.",
      noBooksYet = "Noch keine Hefte. Erstelle eins – ein frisches Rätselheft in wenigen Fingertipps.",
      createBook = "Heft erstellen",
      unnamedBook = "Ohne Namen",
      deleteBook = "Heft löschen",
      deleteConfirmBody = "„{}“ löschen? Das kann nicht rückgängig gemacht werden.",
      replaceWithPreset = "Durch eine Vorlage ersetzen",
      age45 = "4–5 Jahre",
      age67 = "6–7 Jahre",
      age8plus = "ab 8 Jahren",
      travel = "Für unterwegs",
      mathBoost = "Mathe-Training",
      emptyPreset = "Leer",
      coverPage = "Titelseite",
      namePlaceholder = "Name des Hefts",
      emojiLabel = "Heft-Bild",
      printBook = "Heft drucken",
      printingBook = "Wird vorbereitet…",
      addPages = "Seiten hinzufügen",
      empty = "Wähle eine Vorlage oder füge Seiten hinzu.",
      previewLabel = "Vorschau",
      fewer = "Weniger",
      more = "Mehr",
      paperName = "Papier",
      paperBlank = "Blanko",
      paperLined = "Liniert",
      paperSquared = "Kariert",
      paperHandwriting = "Schreiblinien",
      paperKind = "Art",
      paperSize = "Größe",
      paperSmall = "Klein",
      paperMedium = "Mittel",
      paperLarge = "Groß",
      paperDescription = "Blanko, linierte und karierte Blätter und Schreiblinien zum Drucken.",
      reorder = "Neu anordnen",
      share = "Teilen",
      shareCopied = "Link kopiert!",
      shareManual = "Automatisches Kopieren nicht möglich — kopiere diesen Link:",
      saveFailed = "Speichern fehlgeschlagen — der Browser-Speicher ist evtl. voll oder blockiert. Die letzten Änderungen gehen möglicherweise verloren.",
      exportBooks = "Alle exportieren",
      importBooks = "Importieren",
      importFailed = "Diese Datei ist kein Heft-Export."
    ),
    catalog = Catalog(
      title = "Druckkatalog",
      intro = "Alles, was Tandu drucken kann. Tippe auf eine Seite, um sie zu öffnen.",
      printTitle = "Was möchtest du drucken?",
      printCatalog = "Katalog drucken",
      printCatalogText = "Alle Beispielseiten, 9 auf jedem A4-Blatt, jede mit ihrer Nummer. Wähle mit deinem Kind auf Papier aus und suche dann hier die Nummer.",
      open = "Öffnen",
      addToWorkbook = "Zum Rätselheft hinzufügen",
      newBook = "Neues Heft",
      openBook = "Heft öffnen",
      noBook = "Noch kein Heft",
      chooseBook = "Heft wählen",
      changeBook = "Heft wechseln",
      addTo = "Zu „{}“ hinzufügen",
      addToNewBook = "Zu einem neuen Heft hinzufügen",
      showBook = "Blätter im Heft zeigen",
      inBook = "im Heft",
      remove = "Entfernen",
      bookEmpty = "Dieses Heft hat noch keine Blätter. Öffne im Katalog eine Seite und tippe auf „Zum Rätselheft hinzufügen“.",
      sheetCount = counted("Blatt", "Blätter"),
      pageCount = counted("Seite", "Seiten"),
      homeDesc = "Alle Blätter zum Drucken auf einer Seite – lass dein Kind wählen.",
      countCircle = "Zählen und einkreisen",
      countWrite = "Zählen und schreiben",
      numbers = "Zahlen",
      filterAll = "Alle",
      worksheets = "Arbeitsblätter",
      toPlay = "Zum Spielen"
    )
  )

  def of(lang: Lang): Strings = lang match
    case Lang.En => en
    case Lang.Pl => pl
    case Lang.Es => es
    case Lang.Fr => fr
    case Lang.De => de
