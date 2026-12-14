// Generated from miniproyectoSepDic2017\src\main\java\com\calclogic\parse\Comb.g4 by ANTLR 4.8

    
package com.calclogic.parse; 

import com.calclogic.lambdacalculo.*;   
import java.util.LinkedList;
import com.calclogic.entity.Resuelve; 
import com.calclogic.service.SimboloManager;  
    

import org.antlr.v4.runtime.Lexer;
import org.antlr.v4.runtime.CharStream;
import org.antlr.v4.runtime.Token;
import org.antlr.v4.runtime.TokenStream;
import org.antlr.v4.runtime.*;
import org.antlr.v4.runtime.atn.*;
import org.antlr.v4.runtime.dfa.DFA;
import org.antlr.v4.runtime.misc.*;

@SuppressWarnings({"all", "warnings", "unchecked", "unused", "cast"})
public class CombLexer extends Lexer {
	static { RuntimeMetaData.checkVersion("4.8", RuntimeMetaData.VERSION); }

	protected static final DFA[] _decisionToDFA;
	protected static final PredictionContextCache _sharedContextCache =
		new PredictionContextCache();
	public static final int
		DIGITS=1, C=2, X=3, EQUAL=4, TRUE=5, PHI=6, LAMBDA=7, PERIOD=8, K=9, CB=10, 
		O_PAR=11, C_PAR=12, COMMA=13, C_BRACKET=14, O_BRACKET2=15, C_BRACKET2=16, 
		EXP=17, ASSIGN=18, A=19, H=20, D=21, M=22, I=23, L=24, S=25, Si=26, WHITESPACE=27;
	public static String[] channelNames = {
		"DEFAULT_TOKEN_CHANNEL", "HIDDEN"
	};

	public static String[] modeNames = {
		"DEFAULT_MODE"
	};

	private static String[] makeRuleNames() {
		return new String[] {
			"DIGITS", "C", "X", "EQUAL", "TRUE", "PHI", "LAMBDA", "PERIOD", "K", 
			"CB", "O_PAR", "C_PAR", "COMMA", "C_BRACKET", "O_BRACKET2", "C_BRACKET2", 
			"EXP", "ASSIGN", "A", "H", "D", "M", "I", "L", "S", "Si", "WHITESPACE"
		};
	}
	public static final String[] ruleNames = makeRuleNames();

	private static String[] makeLiteralNames() {
		return new String[] {
			null, null, null, null, "'='", "'T'", "'\\Phi_{'", "'\\lambda'", "'.'", 
			"'K'", null, "'('", "')'", "','", "'}'", "'['", "']'", "'}^{'", "':='", 
			"'A^{'", "'H^{'", "'D^{'", "'M_{'", "'I^{'", "'L^{'", "'S^{'", "'S'"
		};
	}
	private static final String[] _LITERAL_NAMES = makeLiteralNames();
	private static String[] makeSymbolicNames() {
		return new String[] {
			null, "DIGITS", "C", "X", "EQUAL", "TRUE", "PHI", "LAMBDA", "PERIOD", 
			"K", "CB", "O_PAR", "C_PAR", "COMMA", "C_BRACKET", "O_BRACKET2", "C_BRACKET2", 
			"EXP", "ASSIGN", "A", "H", "D", "M", "I", "L", "S", "Si", "WHITESPACE"
		};
	}
	private static final String[] _SYMBOLIC_NAMES = makeSymbolicNames();
	public static final Vocabulary VOCABULARY = new VocabularyImpl(_LITERAL_NAMES, _SYMBOLIC_NAMES);

	/**
	 * @deprecated Use {@link #VOCABULARY} instead.
	 */
	@Deprecated
	public static final String[] tokenNames;
	static {
		tokenNames = new String[_SYMBOLIC_NAMES.length];
		for (int i = 0; i < tokenNames.length; i++) {
			tokenNames[i] = VOCABULARY.getLiteralName(i);
			if (tokenNames[i] == null) {
				tokenNames[i] = VOCABULARY.getSymbolicName(i);
			}

			if (tokenNames[i] == null) {
				tokenNames[i] = "<INVALID>";
			}
		}
	}

	@Override
	@Deprecated
	public String[] getTokenNames() {
		return tokenNames;
	}

	@Override

	public Vocabulary getVocabulary() {
		return VOCABULARY;
	}


	public CombLexer(CharStream input) {
		super(input);
		_interp = new LexerATNSimulator(this,_ATN,_decisionToDFA,_sharedContextCache);
	}

	@Override
	public String getGrammarFileName() { return "Comb.g4"; }

	@Override
	public String[] getRuleNames() { return ruleNames; }

	@Override
	public String getSerializedATN() { return _serializedATN; }

	@Override
	public String[] getChannelNames() { return channelNames; }

	@Override
	public String[] getModeNames() { return modeNames; }

	@Override
	public ATN getATN() { return _ATN; }

	public static final String _serializedATN =
		"\3\u608b\ua72a\u8133\ub9ed\u417c\u3be7\u7786\u5964\2\35\u00a8\b\1\4\2"+
		"\t\2\4\3\t\3\4\4\t\4\4\5\t\5\4\6\t\6\4\7\t\7\4\b\t\b\4\t\t\t\4\n\t\n\4"+
		"\13\t\13\4\f\t\f\4\r\t\r\4\16\t\16\4\17\t\17\4\20\t\20\4\21\t\21\4\22"+
		"\t\22\4\23\t\23\4\24\t\24\4\25\t\25\4\26\t\26\4\27\t\27\4\30\t\30\4\31"+
		"\t\31\4\32\t\32\4\33\t\33\4\34\t\34\3\2\3\2\5\2<\n\2\3\2\3\2\7\2@\n\2"+
		"\f\2\16\2C\13\2\3\2\5\2F\n\2\3\3\3\3\3\3\3\3\3\3\3\3\5\3N\n\3\3\4\3\4"+
		"\3\4\3\4\3\4\3\4\5\4V\n\4\3\5\3\5\3\6\3\6\3\7\3\7\3\7\3\7\3\7\3\7\3\7"+
		"\3\b\3\b\3\b\3\b\3\b\3\b\3\b\3\b\3\t\3\t\3\n\3\n\3\13\3\13\3\f\3\f\3\r"+
		"\3\r\3\16\3\16\3\17\3\17\3\20\3\20\3\21\3\21\3\22\3\22\3\22\3\22\3\23"+
		"\3\23\3\23\3\24\3\24\3\24\3\24\3\25\3\25\3\25\3\25\3\26\3\26\3\26\3\26"+
		"\3\27\3\27\3\27\3\27\3\30\3\30\3\30\3\30\3\31\3\31\3\31\3\31\3\32\3\32"+
		"\3\32\3\32\3\33\3\33\3\34\6\34\u00a3\n\34\r\34\16\34\u00a4\3\34\3\34\2"+
		"\2\35\3\3\5\4\7\5\t\6\13\7\r\b\17\t\21\n\23\13\25\f\27\r\31\16\33\17\35"+
		"\20\37\21!\22#\23%\24\'\25)\26+\27-\30/\31\61\32\63\33\65\34\67\35\3\2"+
		"\4\3\2\62;\5\2\13\f\17\17\"\"\2\u00ad\2\3\3\2\2\2\2\5\3\2\2\2\2\7\3\2"+
		"\2\2\2\t\3\2\2\2\2\13\3\2\2\2\2\r\3\2\2\2\2\17\3\2\2\2\2\21\3\2\2\2\2"+
		"\23\3\2\2\2\2\25\3\2\2\2\2\27\3\2\2\2\2\31\3\2\2\2\2\33\3\2\2\2\2\35\3"+
		"\2\2\2\2\37\3\2\2\2\2!\3\2\2\2\2#\3\2\2\2\2%\3\2\2\2\2\'\3\2\2\2\2)\3"+
		"\2\2\2\2+\3\2\2\2\2-\3\2\2\2\2/\3\2\2\2\2\61\3\2\2\2\2\63\3\2\2\2\2\65"+
		"\3\2\2\2\2\67\3\2\2\2\3;\3\2\2\2\5M\3\2\2\2\7U\3\2\2\2\tW\3\2\2\2\13Y"+
		"\3\2\2\2\r[\3\2\2\2\17b\3\2\2\2\21j\3\2\2\2\23l\3\2\2\2\25n\3\2\2\2\27"+
		"p\3\2\2\2\31r\3\2\2\2\33t\3\2\2\2\35v\3\2\2\2\37x\3\2\2\2!z\3\2\2\2#|"+
		"\3\2\2\2%\u0080\3\2\2\2\'\u0083\3\2\2\2)\u0087\3\2\2\2+\u008b\3\2\2\2"+
		"-\u008f\3\2\2\2/\u0093\3\2\2\2\61\u0097\3\2\2\2\63\u009b\3\2\2\2\65\u009f"+
		"\3\2\2\2\67\u00a2\3\2\2\29<\7/\2\2:<\3\2\2\2;9\3\2\2\2;:\3\2\2\2<E\3\2"+
		"\2\2=A\4\63;\2>@\t\2\2\2?>\3\2\2\2@C\3\2\2\2A?\3\2\2\2AB\3\2\2\2BF\3\2"+
		"\2\2CA\3\2\2\2DF\7\62\2\2E=\3\2\2\2ED\3\2\2\2F\4\3\2\2\2GH\7E\2\2HI\7"+
		"a\2\2IN\7}\2\2JK\7e\2\2KL\7a\2\2LN\7}\2\2MG\3\2\2\2MJ\3\2\2\2N\6\3\2\2"+
		"\2OP\7Z\2\2PQ\7a\2\2QV\7}\2\2RS\7z\2\2ST\7a\2\2TV\7}\2\2UO\3\2\2\2UR\3"+
		"\2\2\2V\b\3\2\2\2WX\7?\2\2X\n\3\2\2\2YZ\7V\2\2Z\f\3\2\2\2[\\\7^\2\2\\"+
		"]\7R\2\2]^\7j\2\2^_\7k\2\2_`\7a\2\2`a\7}\2\2a\16\3\2\2\2bc\7^\2\2cd\7"+
		"n\2\2de\7c\2\2ef\7o\2\2fg\7d\2\2gh\7f\2\2hi\7c\2\2i\20\3\2\2\2jk\7\60"+
		"\2\2k\22\3\2\2\2lm\7M\2\2m\24\3\2\2\2no\4de\2o\26\3\2\2\2pq\7*\2\2q\30"+
		"\3\2\2\2rs\7+\2\2s\32\3\2\2\2tu\7.\2\2u\34\3\2\2\2vw\7\177\2\2w\36\3\2"+
		"\2\2xy\7]\2\2y \3\2\2\2z{\7_\2\2{\"\3\2\2\2|}\7\177\2\2}~\7`\2\2~\177"+
		"\7}\2\2\177$\3\2\2\2\u0080\u0081\7<\2\2\u0081\u0082\7?\2\2\u0082&\3\2"+
		"\2\2\u0083\u0084\7C\2\2\u0084\u0085\7`\2\2\u0085\u0086\7}\2\2\u0086(\3"+
		"\2\2\2\u0087\u0088\7J\2\2\u0088\u0089\7`\2\2\u0089\u008a\7}\2\2\u008a"+
		"*\3\2\2\2\u008b\u008c\7F\2\2\u008c\u008d\7`\2\2\u008d\u008e\7}\2\2\u008e"+
		",\3\2\2\2\u008f\u0090\7O\2\2\u0090\u0091\7a\2\2\u0091\u0092\7}\2\2\u0092"+
		".\3\2\2\2\u0093\u0094\7K\2\2\u0094\u0095\7`\2\2\u0095\u0096\7}\2\2\u0096"+
		"\60\3\2\2\2\u0097\u0098\7N\2\2\u0098\u0099\7`\2\2\u0099\u009a\7}\2\2\u009a"+
		"\62\3\2\2\2\u009b\u009c\7U\2\2\u009c\u009d\7`\2\2\u009d\u009e\7}\2\2\u009e"+
		"\64\3\2\2\2\u009f\u00a0\7U\2\2\u00a0\66\3\2\2\2\u00a1\u00a3\t\3\2\2\u00a2"+
		"\u00a1\3\2\2\2\u00a3\u00a4\3\2\2\2\u00a4\u00a2\3\2\2\2\u00a4\u00a5\3\2"+
		"\2\2\u00a5\u00a6\3\2\2\2\u00a6\u00a7\b\34\2\2\u00a78\3\2\2\2\t\2;AEMU"+
		"\u00a4\3\2\3\2";
	public static final ATN _ATN =
		new ATNDeserializer().deserialize(_serializedATN.toCharArray());
	static {
		_decisionToDFA = new DFA[_ATN.getNumberOfDecisions()];
		for (int i = 0; i < _ATN.getNumberOfDecisions(); i++) {
			_decisionToDFA[i] = new DFA(_ATN.getDecisionState(i), i);
		}
	}
}