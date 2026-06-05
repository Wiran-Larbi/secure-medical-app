import React, { useState } from 'react';
import { Box, Typography, Button, Paper, TextField, MenuItem, Divider } from '@mui/material';
import ReactQuill from 'react-quill';
import 'react-quill/dist/quill.snow.css';
import { useNavigate, useParams } from 'react-router-dom';
import { medicalApiService } from '../../services/medicalApiService';

const ClinicalNoteEditor = () => {
    const { mrn, id } = useParams(); // id is optional (for editing draft)
    const navigate = useNavigate();
    const [noteType, setNoteType] = useState('PROGRESS_NOTE');
    const [content, setContent] = useState('');
    const [saving, setSaving] = useState(false);

    const handleSaveDraft = async () => {
        setSaving(true);
        try {
            // let savedNote;
            // if (id) {
            //     savedNote = await medicalApiService.updateDraftNote(mrn, id, { type: noteType, content });
            // } else {
            //     savedNote = await medicalApiService.createDraftNote(mrn, { type: noteType, content });
            // }
            // Mock success
            setTimeout(() => {
                setSaving(false);
                navigate(`/clinician/patients/${mrn}`); // Go back
            }, 1000);
        } catch (error) {
            console.error("Failed to save draft:", error);
            setSaving(false);
        }
    };

    const handleSignNote = async () => {
        if (!id) {
            alert("Save draft first before signing.");
            return;
        }
        // In reality, this might open a signature modal.
        // await medicalApiService.signNote(mrn, id, { clinicianId: 'CLIN-123' });
    };

    return (
        <Box sx={{ width: '100%', maxWidth: 900, margin: '0 auto' }}>
            <Box sx={{ display: 'flex', justifyContent: 'space-between', mb: 3 }}>
                <Button variant="text" onClick={() => navigate(-1)}>&larr; Back</Button>
                <Box>
                    <Button 
                        variant="outlined" 
                        sx={{ mr: 2 }} 
                        onClick={handleSaveDraft}
                        disabled={saving}
                    >
                        {saving ? 'Saving...' : 'Save Draft'}
                    </Button>
                    <Button variant="contained" color="secondary" onClick={handleSignNote}>
                        Sign Note
                    </Button>
                </Box>
            </Box>

            <Paper elevation={0} sx={{ p: 4, borderRadius: 2, border: '1px solid #e0e0e0' }}>
                <Typography variant="h5" sx={{ mb: 3, fontWeight: 600 }}>Clinical Note Editor</Typography>
                <Divider sx={{ mb: 3 }} />
                
                <Box sx={{ display: 'flex', gap: 3, mb: 4 }}>
                    <TextField
                        label="Patient MRN"
                        value={mrn || 'MRN-2026-0001'}
                        disabled
                        size="small"
                        sx={{ flex: 1 }}
                    />
                    <TextField
                        select
                        label="Note Type"
                        value={noteType}
                        onChange={(e) => setNoteType(e.target.value)}
                        size="small"
                        sx={{ flex: 1 }}
                    >
                        <MenuItem value="PROGRESS_NOTE">Progress Note</MenuItem>
                        <MenuItem value="CONSULTATION_NOTE">Consultation Note</MenuItem>
                        <MenuItem value="DISCHARGE_SUMMARY">Discharge Summary</MenuItem>
                        <MenuItem value="AMENDMENT">Amendment</MenuItem>
                    </TextField>
                </Box>

                <Box sx={{ '.ql-editor': { minHeight: 300 } }}>
                    <ReactQuill 
                        theme="snow" 
                        value={content} 
                        onChange={setContent} 
                        placeholder="Type clinical notes here..."
                    />
                </Box>
            </Paper>
        </Box>
    );
};

export default ClinicalNoteEditor;
