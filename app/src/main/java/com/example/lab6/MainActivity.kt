package com.example.lab6

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity(), GameView.Listener {

    private lateinit var gameView: GameView
    private lateinit var tvScore: TextView
    private lateinit var tvGameOverScore: TextView
    private lateinit var layoutGameOver: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        gameView        = findViewById(R.id.gameView)
        tvScore         = findViewById(R.id.tvScore)
        tvGameOverScore = findViewById(R.id.tvGameOverScore)
        layoutGameOver  = findViewById(R.id.layoutGameOver)

        gameView.listener = this

        layoutGameOver.setOnClickListener {
            layoutGameOver.visibility = View.GONE
            tvScore.text = "0"
            gameView.restart()
        }
    }

    override fun onResume() {
        super.onResume()
        gameView.resume()
    }

    override fun onPause() {
        super.onPause()
        gameView.pause()
    }

    override fun onScoreUpdate(score: Int, best: Int) {
        tvScore.text = score.toString()
    }

    override fun onGameOver(score: Int, best: Int) {
        tvGameOverScore.text = getString(R.string.game_over_scores, score, best)
        layoutGameOver.visibility = View.VISIBLE
    }
}
