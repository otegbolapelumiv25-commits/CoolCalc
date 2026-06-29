package com.example.coolcalc

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.util.*
import kotlin.math.*

class ScientificActivity : AppCompatActivity() {

    private lateinit var tvDisplay: TextView
    private lateinit var tvExpression: TextView

    private var currentInput = ""
    private var isRadian = true
    private var lastResult = 0.0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_scientific)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.sciHeader)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(v.paddingLeft, systemBars.top, v.paddingRight, v.paddingBottom)
            insets
        }

        tvDisplay = findViewById(R.id.tvSciDisplay)
        tvExpression = findViewById(R.id.tvSciExpression)

        findViewById<Button>(R.id.btnBack).setOnClickListener { finish() }

        val numButtons = mapOf(
            R.id.btnSci0 to "0", R.id.btnSci1 to "1", R.id.btnSci2 to "2",
            R.id.btnSci3 to "3", R.id.btnSci4 to "4", R.id.btnSci5 to "5",
            R.id.btnSci6 to "6", R.id.btnSci7 to "7", R.id.btnSci8 to "8",
            R.id.btnSci9 to "9", R.id.btnSciDot to "."
        )

        numButtons.forEach { (id, value) ->
            findViewById<Button>(id).setOnClickListener { appendInput(value) }
        }

        val opButtons = mapOf(
            R.id.btnSciAdd to "+", R.id.btnSciSub to "−",
            R.id.btnSciMul to "×", R.id.btnSciDiv to "÷",
            R.id.btnPow to "^", R.id.btnOpenP to "(", R.id.btnCloseP to ")"
        )

        opButtons.forEach { (id, value) ->
            findViewById<Button>(id).setOnClickListener { appendInput(value) }
        }

        val funcButtons = mapOf(
            R.id.btnSin to "sin(", R.id.btnCos to "cos(", R.id.btnTan to "tan(",
            R.id.btnLog to "log(", R.id.btnLn to "ln(", R.id.btnSqrt to "sqrt("
        )

        funcButtons.forEach { (id, value) ->
            findViewById<Button>(id).setOnClickListener { appendInput(value) }
        }

        findViewById<Button>(R.id.btnPi).setOnClickListener { appendInput("π") }
        findViewById<Button>(R.id.btnE).setOnClickListener { appendInput("e") }
        findViewById<Button>(R.id.btnSciAC).setOnClickListener { clear() }
        findViewById<Button>(R.id.btnSciDel).setOnClickListener { delete() }
        findViewById<Button>(R.id.btnSciEq).setOnClickListener { calculate() }

        findViewById<Button>(R.id.btnRad).setOnClickListener { isRadian = true; updateModeIndicator() }
        findViewById<Button>(R.id.btnDeg).setOnClickListener { isRadian = false; updateModeIndicator() }
        
        findViewById<Button>(R.id.btnFact).setOnClickListener { appendInput("!") }
        findViewById<Button>(R.id.btnInv).setOnClickListener { appendInput("^-1") }
        findViewById<Button>(R.id.btnSciPerc).setOnClickListener { appendInput("%") }

        updateModeIndicator()
    }

    private fun appendInput(value: String) {
        currentInput += value
        tvExpression.text = currentInput
    }

    private fun clear() {
        currentInput = ""
        tvExpression.text = ""
        tvDisplay.text = "0"
    }

    private fun delete() {
        if (currentInput.isNotEmpty()) {
            currentInput = currentInput.dropLast(1)
            tvExpression.text = currentInput
        }
    }

    private fun updateModeIndicator() {
        val radBtn = findViewById<Button>(R.id.btnRad)
        val degBtn = findViewById<Button>(R.id.btnDeg)
        if (isRadian) {
            radBtn.alpha = 1.0f
            degBtn.alpha = 0.5f
        } else {
            radBtn.alpha = 0.5f
            degBtn.alpha = 1.0f
        }
    }

    private fun calculate() {
        try {
            val result = evaluateExpression(currentInput)
            tvDisplay.text = formatResult(result)
            lastResult = result
        } catch (e: Exception) {
            tvDisplay.text = "Error"
        }
    }

    private fun formatResult(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return "Error"
        if (value == floor(value) && abs(value) < 1e15) return value.toLong().toString()
        val s = "%.8g".format(Locale.US, value)
        return if (s.contains(".") && !s.contains("e", true)) s.trimEnd('0').trimEnd('.') else s
    }

    private fun evaluateExpression(expr: String): Double {
        var cleanExpr = expr.replace("×", "*").replace("−", "-").replace("÷", "/")
            .replace("π", PI.toString()).replace("e", E.toString())
        
        // Very basic evaluator for demo purposes
        // In a real app, a proper parser like Exp4j or a custom recursive descent parser should be used.
        return ExpressionEvaluator(isRadian).eval(cleanExpr)
    }

    class ExpressionEvaluator(private val isRadian: Boolean) {
        fun eval(str: String): Double {
            return object : Any() {
                var pos = -1
                var ch = 0

                fun nextChar() {
                    ch = if (++pos < str.length) str[pos].toInt() else -1
                }

                fun eat(charToEat: Int): Boolean {
                    while (ch == ' '.toInt()) nextChar()
                    if (ch == charToEat) {
                        nextChar()
                        return true
                    }
                    return false
                }

                fun parse(): Double {
                    nextChar()
                    val x = parseExpression()
                    if (pos < str.length) throw RuntimeException("Unexpected: " + ch.toChar())
                    return x
                }

                fun parseExpression(): Double {
                    var x = parseTerm()
                    while (true) {
                        if (eat('+'.toInt())) x += parseTerm()
                        else if (eat('-'.toInt())) x -= parseTerm()
                        else return x
                    }
                }

                fun parseTerm(): Double {
                    var x = parseFactor()
                    while (true) {
                        if (eat('*'.toInt())) x *= parseFactor()
                        else if (eat('/'.toInt())) x /= parseFactor()
                        else return x
                    }
                }

                fun parseFactor(): Double {
                    if (eat('+'.toInt())) return parseFactor()
                    if (eat('-'.toInt())) return -parseFactor()
                    var x: Double
                    val startPos = pos
                    if (eat('('.toInt())) {
                        x = parseExpression()
                        eat(')'.toInt())
                    } else if (ch >= '0'.toInt() && ch <= '9'.toInt() || ch == '.'.toInt()) {
                        while (ch >= '0'.toInt() && ch <= '9'.toInt() || ch == '.'.toInt()) nextChar()
                        x = str.substring(startPos, pos).toDouble()
                    } else if (ch >= 'a'.toInt() && ch <= 'z'.toInt()) {
                        while (ch >= 'a'.toInt() && ch <= 'z'.toInt()) nextChar()
                        val func = str.substring(startPos, pos)
                        x = parseFactor()
                        x = when (func) {
                            "sin" -> if (isRadian) sin(x) else sin(Math.toRadians(x))
                            "cos" -> if (isRadian) cos(x) else cos(Math.toRadians(x))
                            "tan" -> if (isRadian) tan(x) else tan(Math.toRadians(x))
                            "sqrt" -> sqrt(x)
                            "log" -> log10(x)
                            "ln" -> ln(x)
                            else -> throw RuntimeException("Unknown function: $func")
                        }
                    } else {
                        throw RuntimeException("Unexpected: " + ch.toChar())
                    }
                    
                    if (eat('^'.toInt())) x = x.pow(parseFactor())
                    if (eat('!'.toInt())) x = factorial(x)
                    
                    return x
                }

                private fun factorial(n: Double): Double {
                    if (n < 0) return Double.NaN
                    if (n == 0.0) return 1.0
                    var res = 1.0
                    for (i in 1..n.toInt()) res *= i
                    return res
                }
            }.parse()
        }
    }
}